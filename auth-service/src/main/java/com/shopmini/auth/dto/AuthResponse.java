package com.shopmini.auth.dto;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        UserProfileResponse user
) {

    public static AuthResponse bearer(String accessToken, String refreshToken, UserProfileResponse user) {
        return new AuthResponse(accessToken, refreshToken, "Bearer", user);
    }
}
