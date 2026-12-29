package com.shopmini.auth.service;

import com.shopmini.auth.dto.AuthResponse;
import com.shopmini.auth.dto.ChangePasswordRequest;
import com.shopmini.auth.dto.LoginRequest;
import com.shopmini.auth.dto.RefreshTokenRequest;
import com.shopmini.auth.dto.RegisterRequest;
import com.shopmini.auth.dto.UpdateProfileRequest;
import com.shopmini.auth.dto.UserProfileResponse;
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
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;
    private final RabbitTemplate rabbitTemplate;
    private final long refreshTokenExpirationMs;

    public AuthService(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenService jwtTokenService,
            RabbitTemplate rabbitTemplate,
            @Value("${app.jwt.refresh-expiration-ms:604800000}") long refreshTokenExpirationMs
    ) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
        this.rabbitTemplate = rabbitTemplate;
        this.refreshTokenExpirationMs = refreshTokenExpirationMs;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = normalizeEmail(request.email());
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw AppException.conflict("Email đã được đăng ký");
        }

        User user = new User();
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName().trim());
        user.setPhone(request.phone() != null ? request.phone().trim() : null);
        user.setRole(Role.CUSTOMER);
        user.setActive(true);

        User savedUser = userRepository.save(user);

        UserRegisteredEventPayload payload = new UserRegisteredEventPayload(
                savedUser.getId(),
                savedUser.getEmail(),
                savedUser.getFullName()
        );
        rabbitTemplate.convertAndSend(
                ShopEvents.EXCHANGE,
                ShopEvents.USER_REGISTERED,
                EventEnvelope.of(ShopEvents.USER_REGISTERED, payload)
        );

        return issueTokenPair(savedUser);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = normalizeEmail(request.email());
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> AppException.unauthorized("Email hoặc mật khẩu không chính xác"));

        if (!user.isActive() || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw AppException.unauthorized("Email hoặc mật khẩu không chính xác");
        }

        return issueTokenPair(user);
    }

    @Transactional
    public AuthResponse refresh(RefreshTokenRequest request) {
        RefreshToken existingToken = refreshTokenRepository.findByToken(request.refreshToken())
                .orElseThrow(() -> AppException.unauthorized("Refresh token không hợp lệ"));

        if (existingToken.isRevoked() || existingToken.getExpiresAt().isBefore(Instant.now())) {
            throw AppException.unauthorized("Refresh token đã hết hạn hoặc bị thu hồi");
        }

        User user = existingToken.getUser();
        if (user == null || !user.isActive()) {
            throw AppException.unauthorized("Tài khoản không còn hoạt động");
        }

        existingToken.setRevoked(true);
        refreshTokenRepository.save(existingToken);

        return issueTokenPair(user);
    }

    @Transactional
    public void logout(RefreshTokenRequest request) {
        refreshTokenRepository.findByToken(request.refreshToken())
                .ifPresent(token -> {
                    token.setRevoked(true);
                    refreshTokenRepository.save(token);
                });
    }

    @Transactional(readOnly = true)
    public UserProfileResponse getCurrentUser(Long userId) {
        User user = findUserOrThrow(userId);
        return UserProfileResponse.from(user);
    }

    @Transactional
    public UserProfileResponse updateProfile(Long userId, UpdateProfileRequest request) {
        User user = findUserOrThrow(userId);
        user.setFullName(request.fullName().trim());
        user.setPhone(request.phone() != null ? request.phone().trim() : null);
        return UserProfileResponse.from(userRepository.save(user));
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = findUserOrThrow(userId);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw AppException.badRequest("Mật khẩu hiện tại không chính xác");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
    }

    private User findUserOrThrow(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy người dùng"));
    }

    private AuthResponse issueTokenPair(User user) {
        String accessToken = jwtTokenService.generateAccessToken(
                user.getId(),
                user.getEmail(),
                List.of(user.getRole().name())
        );

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setToken(UUID.randomUUID().toString() + "-" + UUID.randomUUID());
        refreshToken.setUser(user);
        refreshToken.setExpiresAt(Instant.now().plusMillis(refreshTokenExpirationMs));
        refreshToken.setRevoked(false);
        refreshTokenRepository.save(refreshToken);

        return AuthResponse.bearer(accessToken, refreshToken.getToken(), UserProfileResponse.from(user));
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
