package com.shopmini.payment.controller;

import com.shopmini.common.exception.AppException;

import java.util.Arrays;

final class RequestHeaderUtils {

    private RequestHeaderUtils() {
    }

    static Long resolveUserId(String userIdHeader, boolean isAdmin) {
        if (userIdHeader == null || userIdHeader.isBlank()) {
            if (isAdmin) {
                return null;
            }
            throw AppException.unauthorized("Thiếu thông tin người dùng (X-User-Id)");
        }
        try {
            return Long.parseLong(userIdHeader.trim());
        } catch (NumberFormatException ex) {
            throw AppException.badRequest("Header X-User-Id không hợp lệ");
        }
    }

    static boolean isAdmin(String rolesHeader) {
        if (rolesHeader == null || rolesHeader.isBlank()) {
            return false;
        }
        return Arrays.stream(rolesHeader.split(","))
                .map(String::trim)
                .anyMatch(role -> "ADMIN".equalsIgnoreCase(role) || "ROLE_ADMIN".equalsIgnoreCase(role));
    }
}
