package com.shopmini.common.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtTokenServiceTest {

    private static final String SECRET = "shop-mini-test-secret-key-at-least-32-bytes-long";
    private static final String OTHER_SECRET = "another-secret-key-that-is-also-at-least-32-bytes";

    @Test
    void shouldGenerateAndParseAccessTokenWithUserIdEmailAndRoles() {
        JwtTokenService service = new JwtTokenService(SECRET, 60_000L);

        String token = service.generateAccessToken(42L, "khachhang@shopmini.vn", List.of("ROLE_CUSTOMER", "ROLE_ADMIN"));

        assertThat(service.isValid(token)).isTrue();
        Claims claims = service.parseClaims(token);
        assertThat(service.extractUserId(claims)).isEqualTo(42L);
        assertThat(service.extractEmail(claims)).isEqualTo("khachhang@shopmini.vn");
        assertThat(service.extractRoles(claims)).containsExactly("ROLE_CUSTOMER", "ROLE_ADMIN");
    }

    @Test
    void shouldRejectExpiredToken() {
        JwtTokenService service = new JwtTokenService(SECRET, -1_000L);

        String expiredToken = service.generateAccessToken(1L, "user@shopmini.vn", List.of("ROLE_CUSTOMER"));

        assertThat(service.isValid(expiredToken)).isFalse();
        assertThatThrownBy(() -> service.parseClaims(expiredToken))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void shouldRejectTamperedToken() {
        JwtTokenService service = new JwtTokenService(SECRET, 60_000L);

        String token = service.generateAccessToken(7L, "user@shopmini.vn", List.of("ROLE_CUSTOMER"));
        String tamperedToken = token.substring(0, token.length() - 4) + "AAAA";

        assertThat(service.isValid(tamperedToken)).isFalse();
        assertThatThrownBy(() -> service.parseClaims(tamperedToken))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void shouldRejectTokenSignedWithDifferentSecret() {
        JwtTokenService issuer = new JwtTokenService(OTHER_SECRET, 60_000L);
        JwtTokenService verifier = new JwtTokenService(SECRET, 60_000L);

        String token = issuer.generateAccessToken(9L, "other@shopmini.vn", List.of("ROLE_CUSTOMER"));

        assertThat(verifier.isValid(token)).isFalse();
        assertThatThrownBy(() -> verifier.parseClaims(token))
                .isInstanceOf(JwtException.class);
    }
}
