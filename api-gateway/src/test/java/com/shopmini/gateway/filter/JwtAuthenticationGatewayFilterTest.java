package com.shopmini.gateway.filter;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.shopmini.common.security.JwtTokenService;
import com.shopmini.common.security.UserContextHeaders;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class JwtAuthenticationGatewayFilterTest {

    private static final String TEST_SECRET = "shop-mini-test-jwt-secret-key-at-least-32-bytes";

    private JwtTokenService jwtTokenService;
    private ObjectMapper objectMapper;
    private JwtAuthenticationGatewayFilter filter;

    @BeforeEach
    void setUp() {
        jwtTokenService = new JwtTokenService(TEST_SECRET, 900_000L);
        objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        filter = new JwtAuthenticationGatewayFilter(jwtTokenService, objectMapper);
    }

    @Test
    void publicRouteShouldPassThroughAndStripSpoofedUserHeaders() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/v1/products")
                .header(UserContextHeaders.USER_ID, "999")
                .header(UserContextHeaders.USER_EMAIL, "spoofed@evil.com")
                .header(UserContextHeaders.USER_ROLES, "ADMIN")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();
        GatewayFilterChain chain = ex -> {
            forwarded.set(ex);
            return Mono.empty();
        };

        StepVerifier.create(filter.filter(exchange, chain))
                .verifyComplete();

        assertThat(forwarded.get()).isNotNull();
        HttpHeaders forwardedHeaders = forwarded.get().getRequest().getHeaders();
        assertThat(forwardedHeaders.containsKey(UserContextHeaders.USER_ID)).isFalse();
        assertThat(forwardedHeaders.containsKey(UserContextHeaders.USER_EMAIL)).isFalse();
        assertThat(forwardedHeaders.containsKey(UserContextHeaders.USER_ROLES)).isFalse();
    }

    @Test
    void protectedRouteWithoutAuthorizationHeaderShouldReturn401() throws Exception {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/v1/orders").build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        AtomicReference<Boolean> chainCalled = new AtomicReference<>(false);
        GatewayFilterChain chain = ex -> {
            chainCalled.set(true);
            return Mono.empty();
        };

        StepVerifier.create(filter.filter(exchange, chain))
                .verifyComplete();

        assertThat(chainCalled.get()).isFalse();
        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);

        String body = exchange.getResponse().getBodyAsString().block();
        JsonNode json = objectMapper.readTree(body);
        assertThat(json.get("success").asBoolean()).isFalse();
        assertThat(json.get("message").asText()).isNotBlank();
    }

    @Test
    void adminRouteWithCustomerJwtShouldReturn403() throws Exception {
        String customerToken = jwtTokenService.generateAccessToken(42L, "customer@shopmini.vn", List.of("CUSTOMER"));
        MockServerHttpRequest request = MockServerHttpRequest.post("/api/v1/admin/products")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + customerToken)
                .header(UserContextHeaders.USER_ROLES, "ADMIN")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        AtomicReference<Boolean> chainCalled = new AtomicReference<>(false);
        GatewayFilterChain chain = ex -> {
            chainCalled.set(true);
            return Mono.empty();
        };

        StepVerifier.create(filter.filter(exchange, chain))
                .verifyComplete();

        assertThat(chainCalled.get()).isFalse();
        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        String body = exchange.getResponse().getBodyAsString().block();
        JsonNode json = objectMapper.readTree(body);
        assertThat(json.get("success").asBoolean()).isFalse();
        assertThat(json.get("message").asText()).isNotBlank();
    }

    @Test
    void adminRouteWithAdminJwtShouldPassThroughWithTrustedHeaders() {
        String adminToken = jwtTokenService.generateAccessToken(1L, "admin@shopmini.vn", List.of("ADMIN"));
        MockServerHttpRequest request = MockServerHttpRequest.post("/api/v1/admin/products")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .header(UserContextHeaders.USER_ID, "999")
                .header(UserContextHeaders.USER_EMAIL, "spoofed@evil.com")
                .header(UserContextHeaders.USER_ROLES, "CUSTOMER")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();
        GatewayFilterChain chain = ex -> {
            forwarded.set(ex);
            return Mono.empty();
        };

        StepVerifier.create(filter.filter(exchange, chain))
                .verifyComplete();

        assertThat(forwarded.get()).isNotNull();
        HttpHeaders forwardedHeaders = forwarded.get().getRequest().getHeaders();
        assertThat(forwardedHeaders.getFirst(UserContextHeaders.USER_ID)).isEqualTo("1");
        assertThat(forwardedHeaders.getFirst(UserContextHeaders.USER_EMAIL)).isEqualTo("admin@shopmini.vn");
        assertThat(forwardedHeaders.getFirst(UserContextHeaders.USER_ROLES)).isEqualTo("ADMIN");
    }

    @Test
    void internalRouteShouldBeRejectedWith403() throws Exception {
        String adminToken = jwtTokenService.generateAccessToken(1L, "admin@shopmini.vn", List.of("ADMIN"));
        MockServerHttpRequest request = MockServerHttpRequest.post("/internal/inventory/reserve")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        AtomicReference<Boolean> chainCalled = new AtomicReference<>(false);
        GatewayFilterChain chain = ex -> {
            chainCalled.set(true);
            return Mono.empty();
        };

        StepVerifier.create(filter.filter(exchange, chain))
                .verifyComplete();

        assertThat(chainCalled.get()).isFalse();
        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        String body = exchange.getResponse().getBodyAsString().block();
        JsonNode json = objectMapper.readTree(body);
        assertThat(json.get("success").asBoolean()).isFalse();
        assertThat(json.get("message").asText()).isNotBlank();
    }
}
