package com.shopmini.auth.dto;

public record UserRegisteredEventPayload(
        Long userId,
        String email,
        String fullName
) {
}
