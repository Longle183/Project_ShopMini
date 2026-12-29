package com.shopmini.gateway.filter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shopmini.common.dto.ApiResponse;
import com.shopmini.common.security.JwtTokenService;
import com.shopmini.common.security.UserContextHeaders;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;

@Component
public class JwtAuthenticationGatewayFilter implements GlobalFilter, Ordered {

    private static final String BEARER_PREFIX = "Bearer ";

    private static final Set<String> PUBLIC_AUTH_PATHS = Set.of(
            "/api/v1/auth/login",
            "/api/v1/auth/register",
            "/api/v1/auth/refresh",
            "/api/v1/auth/logout"
    );

    private final JwtTokenService jwtTokenService;
    private final ObjectMapper objectMapper;

    public JwtAuthenticationGatewayFilter(JwtTokenService jwtTokenService, ObjectMapper objectMapper) {
        this.jwtTokenService = jwtTokenService;
        this.objectMapper = objectMapper;
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 10;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest sanitizedRequest = exchange.getRequest().mutate()
                .headers(headers -> {
                    headers.remove(UserContextHeaders.USER_ID);
                    headers.remove(UserContextHeaders.USER_EMAIL);
                    headers.remove(UserContextHeaders.USER_ROLES);
                })
                .build();
        ServerWebExchange sanitizedExchange = exchange.mutate().request(sanitizedRequest).build();

        String path = sanitizedRequest.getURI().getPath();
        HttpMethod method = sanitizedRequest.getMethod();

        if (isInternalPath(path)) {
            return writeErrorResponse(sanitizedExchange, HttpStatus.FORBIDDEN,
                    "Truy cập endpoint nội bộ bị từ chối");
        }

        if (HttpMethod.OPTIONS.equals(method) || isPublicRoute(path, method)) {
            return chain.filter(sanitizedExchange);
        }

        String authHeader = sanitizedRequest.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
            return writeErrorResponse(sanitizedExchange, HttpStatus.UNAUTHORIZED,
                    "Thiếu hoặc sai định dạng mã xác thực");
        }

        String token = authHeader.substring(BEARER_PREFIX.length()).trim();
        if (token.isEmpty()) {
            return writeErrorResponse(sanitizedExchange, HttpStatus.UNAUTHORIZED,
                    "Thiếu hoặc sai định dạng mã xác thực");
        }

        Claims claims;
        Long userId;
        String email;
        List<String> roles;
        try {
            claims = jwtTokenService.parseClaims(token);
            userId = jwtTokenService.extractUserId(claims);
            email = jwtTokenService.extractEmail(claims);
            roles = jwtTokenService.extractRoles(claims);
        } catch (JwtException | IllegalArgumentException ex) {
            return writeErrorResponse(sanitizedExchange, HttpStatus.UNAUTHORIZED,
                    "Mã xác thực không hợp lệ hoặc đã hết hạn");
        }

        if (isAdminPath(path) && !hasAdminRole(roles)) {
            return writeErrorResponse(sanitizedExchange, HttpStatus.FORBIDDEN,
                    "Bạn không có quyền truy cập tài nguyên quản trị");
        }

        String safeEmail = email == null ? "" : email;
        String joinedRoles = String.join(",", roles);

        ServerHttpRequest authenticatedRequest = sanitizedRequest.mutate()
                .headers(headers -> {
                    headers.set(UserContextHeaders.USER_ID, String.valueOf(userId));
                    headers.set(UserContextHeaders.USER_EMAIL, safeEmail);
                    headers.set(UserContextHeaders.USER_ROLES, joinedRoles);
                })
                .build();

        return chain.filter(sanitizedExchange.mutate().request(authenticatedRequest).build());
    }

    private boolean isInternalPath(String path) {
        return "/internal".equals(path) || path.startsWith("/internal/");
    }

    private boolean isAdminPath(String path) {
        return "/api/v1/admin".equals(path) || path.startsWith("/api/v1/admin/");
    }

    private boolean isPublicRoute(String path, HttpMethod method) {
        if (PUBLIC_AUTH_PATHS.contains(path)) {
            return true;
        }
        if ("/actuator/health".equals(path) || path.startsWith("/actuator/health/")) {
            return true;
        }
        if (HttpMethod.POST.equals(method) && "/api/v1/payments/webhook".equals(path)) {
            return true;
        }
        if (HttpMethod.GET.equals(method)) {
            return matchesPrefix(path, "/api/v1/categories")
                    || matchesPrefix(path, "/api/v1/brands")
                    || matchesPrefix(path, "/api/v1/products");
        }
        return false;
    }

    private boolean matchesPrefix(String path, String prefix) {
        return prefix.equals(path) || path.startsWith(prefix + "/");
    }

    private boolean hasAdminRole(List<String> roles) {
        return roles.stream().anyMatch(role ->
                "ADMIN".equalsIgnoreCase(role) || "ROLE_ADMIN".equalsIgnoreCase(role));
    }

    private Mono<Void> writeErrorResponse(ServerWebExchange exchange, HttpStatus status, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        byte[] payload;
        try {
            payload = objectMapper.writeValueAsBytes(ApiResponse.error(message));
        } catch (JsonProcessingException ex) {
            String fallback = "{\"success\":false,\"message\":\"" + message + "\",\"data\":null}";
            payload = fallback.getBytes(StandardCharsets.UTF_8);
        }

        DataBuffer buffer = response.bufferFactory().wrap(payload);
        return response.writeWith(Mono.just(buffer));
    }
}
