package com.shopmini.auth.controller;

import com.shopmini.auth.dto.ChangePasswordRequest;
import com.shopmini.auth.dto.UpdateProfileRequest;
import com.shopmini.auth.dto.UserProfileResponse;
import com.shopmini.auth.service.AuthService;
import com.shopmini.common.dto.ApiResponse;
import com.shopmini.common.exception.AppException;
import com.shopmini.common.security.UserContextHeaders;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final AuthService authService;

    public UserController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserProfileResponse>> getMe(
            @RequestHeader(value = UserContextHeaders.USER_ID, required = false) String userIdHeader
    ) {
        Long userId = parseRequiredUserId(userIdHeader);
        return ResponseEntity.ok(ApiResponse.ok(authService.getCurrentUser(userId)));
    }

    @PutMapping("/me")
    public ResponseEntity<ApiResponse<UserProfileResponse>> updateMe(
            @RequestHeader(value = UserContextHeaders.USER_ID, required = false) String userIdHeader,
            @Valid @RequestBody UpdateProfileRequest request
    ) {
        Long userId = parseRequiredUserId(userIdHeader);
        UserProfileResponse updated = authService.updateProfile(userId, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Cập nhật thông tin cá nhân thành công"));
    }

    @PutMapping("/me/password")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @RequestHeader(value = UserContextHeaders.USER_ID, required = false) String userIdHeader,
            @Valid @RequestBody ChangePasswordRequest request
    ) {
        Long userId = parseRequiredUserId(userIdHeader);
        authService.changePassword(userId, request);
        return ResponseEntity.ok(ApiResponse.ok(null, "Đổi mật khẩu thành công"));
    }

    private Long parseRequiredUserId(String userIdHeader) {
        if (userIdHeader == null || userIdHeader.isBlank()) {
            throw AppException.unauthorized("Thiếu thông tin xác thực người dùng");
        }
        try {
            return Long.parseLong(userIdHeader.trim());
        } catch (NumberFormatException ex) {
            throw AppException.unauthorized("Thông tin xác thực người dùng không hợp lệ");
        }
    }
}
