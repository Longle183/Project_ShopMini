package com.shopmini.auth.service;

import com.shopmini.auth.dto.AuthResponse;
import com.shopmini.auth.dto.LoginRequest;
import com.shopmini.auth.dto.RefreshTokenRequest;
import com.shopmini.auth.dto.RegisterRequest;
import com.shopmini.auth.dto.UserRegisteredEventPayload;
import com.shopmini.auth.entity.RefreshToken;
import com.shopmini.auth.entity.Role;
import com.shopmini.auth.entity.User;
import com.shopmini.auth.repository.RefreshTokenRepository;
import com.shopmini.auth.repository.UserRepository;
import com.shopmini.common.event.EventEnvelope;
import com.shopmini.common.event.ShopEvents;
import com.shopmini.common.exception.AppException;
import com.shopmini.common.security.JwtTokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String TEST_SECRET = "shop-mini-test-jwt-secret-key-at-least-32-bytes";
    private static final long ACCESS_EXP_MS = 900_000L;
    private static final long REFRESH_EXP_MS = 604_800_000L;

    @Mock
    private UserRepository userRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private RabbitTemplate rabbitTemplate;

    private PasswordEncoder passwordEncoder;
    private JwtTokenService jwtTokenService;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        jwtTokenService = new JwtTokenService(TEST_SECRET, ACCESS_EXP_MS);
        authService = new AuthService(
                userRepository,
                refreshTokenRepository,
                passwordEncoder,
                jwtTokenService,
                rabbitTemplate,
                REFRESH_EXP_MS
        );
    }

    @Test
    void register_newUser_hashesPasswordAndPublishesEvent() {
        RegisterRequest request = new RegisterRequest(
                "khachhang@shopmini.local",
                "Secret@123",
                "Nguyễn Văn A",
                "0901234567"
        );

        when(userRepository.existsByEmail("khachhang@shopmini.local")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User u = invocation.getArgument(0);
            u.setId(10L);
            return u;
        });
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AuthResponse response = authService.register(request);

        assertThat(response.accessToken()).isNotBlank();
        assertThat(jwtTokenService.isValid(response.accessToken())).isTrue();
        assertThat(response.refreshToken()).isNotBlank();
        assertThat(response.user().email()).isEqualTo("khachhang@shopmini.local");
        assertThat(response.user().role()).isEqualTo(Role.CUSTOMER);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User savedUser = userCaptor.getValue();
        assertThat(savedUser.getPasswordHash()).isNotEqualTo("Secret@123");
        assertThat(passwordEncoder.matches("Secret@123", savedUser.getPasswordHash())).isTrue();
        assertThat(savedUser.getRole()).isEqualTo(Role.CUSTOMER);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<EventEnvelope<UserRegisteredEventPayload>> eventCaptor = ArgumentCaptor.forClass(EventEnvelope.class);
        verify(rabbitTemplate).convertAndSend(
                eq(ShopEvents.EXCHANGE),
                eq(ShopEvents.USER_REGISTERED),
                eventCaptor.capture()
        );
        EventEnvelope<UserRegisteredEventPayload> envelope = eventCaptor.getValue();
        assertThat(envelope.eventType()).isEqualTo(ShopEvents.USER_REGISTERED);
        assertThat(envelope.payload().userId()).isEqualTo(10L);
        assertThat(envelope.payload().email()).isEqualTo("khachhang@shopmini.local");
        assertThat(envelope.payload().fullName()).isEqualTo("Nguyễn Văn A");
    }

    @Test
    void register_duplicateEmail_throwsConflict() {
        RegisterRequest request = new RegisterRequest(
                "dup@shopmini.local",
                "Secret@123",
                "Trần Thị B",
                "0909999999"
        );

        when(userRepository.existsByEmail("dup@shopmini.local")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getStatus()).isEqualTo(HttpStatus.CONFLICT));

        verify(userRepository, never()).save(any());
        verify(rabbitTemplate, never()).convertAndSend(any(String.class), any(String.class), any(Object.class));
    }

    @Test
    void login_validCredentials_returnsAccessAndRefreshTokens() {
        User user = new User();
        user.setId(1L);
        user.setEmail("customer@shopmini.local");
        user.setPasswordHash(passwordEncoder.encode("Customer@123"));
        user.setFullName("Nguyễn Văn Khách");
        user.setRole(Role.CUSTOMER);
        user.setActive(true);

        when(userRepository.findByEmail("customer@shopmini.local")).thenReturn(Optional.of(user));
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AuthResponse response = authService.login(new LoginRequest("customer@shopmini.local", "Customer@123"));

        assertThat(response.accessToken()).isNotBlank();
        assertThat(jwtTokenService.isValid(response.accessToken())).isTrue();
        assertThat(response.refreshToken()).isNotBlank();
        assertThat(response.user().id()).isEqualTo(1L);
    }

    @Test
    void login_invalidPassword_throwsUnauthorized() {
        User user = new User();
        user.setId(1L);
        user.setEmail("customer@shopmini.local");
        user.setPasswordHash(passwordEncoder.encode("Customer@123"));
        user.setRole(Role.CUSTOMER);
        user.setActive(true);

        when(userRepository.findByEmail("customer@shopmini.local")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.login(new LoginRequest("customer@shopmini.local", "WrongPass!")))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    void refresh_validToken_rotatesAndRevokesOldToken() {
        User user = new User();
        user.setId(2L);
        user.setEmail("customer@shopmini.local");
        user.setFullName("Nguyễn Văn Khách");
        user.setRole(Role.CUSTOMER);
        user.setActive(true);

        RefreshToken oldToken = new RefreshToken();
        oldToken.setId(100L);
        oldToken.setToken("old-refresh-token-value");
        oldToken.setUser(user);
        oldToken.setExpiresAt(Instant.now().plusSeconds(3600));
        oldToken.setRevoked(false);

        when(refreshTokenRepository.findByToken("old-refresh-token-value")).thenReturn(Optional.of(oldToken));
        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AuthResponse response = authService.refresh(new RefreshTokenRequest("old-refresh-token-value"));

        assertThat(oldToken.isRevoked()).isTrue();
        assertThat(response.accessToken()).isNotBlank();
        assertThat(jwtTokenService.isValid(response.accessToken())).isTrue();
        assertThat(response.refreshToken()).isNotBlank();
        assertThat(response.refreshToken()).isNotEqualTo("old-refresh-token-value");
    }

    @Test
    void refresh_revokedToken_throwsUnauthorized() {
        User user = new User();
        user.setId(2L);
        user.setEmail("customer@shopmini.local");
        user.setRole(Role.CUSTOMER);
        user.setActive(true);

        RefreshToken revokedToken = new RefreshToken();
        revokedToken.setId(101L);
        revokedToken.setToken("revoked-token");
        revokedToken.setUser(user);
        revokedToken.setExpiresAt(Instant.now().plusSeconds(3600));
        revokedToken.setRevoked(true);

        when(refreshTokenRepository.findByToken("revoked-token")).thenReturn(Optional.of(revokedToken));

        assertThatThrownBy(() -> authService.refresh(new RefreshTokenRequest("revoked-token")))
                .isInstanceOf(AppException.class)
                .satisfies(ex -> assertThat(((AppException) ex).getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));
    }
}
