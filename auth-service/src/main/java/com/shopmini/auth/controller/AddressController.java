package com.shopmini.auth.controller;

import com.shopmini.auth.dto.AddressRequest;
import com.shopmini.auth.dto.AddressResponse;
import com.shopmini.auth.service.AddressService;
import com.shopmini.common.dto.ApiResponse;
import com.shopmini.common.exception.AppException;
import com.shopmini.common.security.UserContextHeaders;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/addresses")
public class AddressController {

    private final AddressService addressService;

    public AddressController(AddressService addressService) {
        this.addressService = addressService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<AddressResponse>>> listAddresses(
            @RequestHeader(value = UserContextHeaders.USER_ID, required = false) String userIdHeader
    ) {
        Long userId = parseRequiredUserId(userIdHeader);
        return ResponseEntity.ok(ApiResponse.ok(addressService.listAddresses(userId)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<AddressResponse>> createAddress(
            @RequestHeader(value = UserContextHeaders.USER_ID, required = false) String userIdHeader,
            @Valid @RequestBody AddressRequest request
    ) {
        Long userId = parseRequiredUserId(userIdHeader);
        AddressResponse created = addressService.createAddress(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Thêm địa chỉ giao hàng thành công"));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<AddressResponse>> updateAddress(
            @RequestHeader(value = UserContextHeaders.USER_ID, required = false) String userIdHeader,
            @PathVariable Long id,
            @Valid @RequestBody AddressRequest request
    ) {
        Long userId = parseRequiredUserId(userIdHeader);
        AddressResponse updated = addressService.updateAddress(userId, id, request);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Cập nhật địa chỉ giao hàng thành công"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteAddress(
            @RequestHeader(value = UserContextHeaders.USER_ID, required = false) String userIdHeader,
            @PathVariable Long id
    ) {
        Long userId = parseRequiredUserId(userIdHeader);
        addressService.deleteAddress(userId, id);
        return ResponseEntity.ok(ApiResponse.ok(null, "Xóa địa chỉ giao hàng thành công"));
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
