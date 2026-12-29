package com.shopmini.payment.controller;

import com.shopmini.common.dto.ApiResponse;
import com.shopmini.common.security.UserContextHeaders;
import com.shopmini.payment.dto.MockFailRequest;
import com.shopmini.payment.dto.PayOSWebhookRequest;
import com.shopmini.payment.dto.PaymentResponse;
import com.shopmini.payment.service.PaymentService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping("/order/{orderId}")
    public ApiResponse<PaymentResponse> getPaymentByOrderId(
            @RequestHeader(value = UserContextHeaders.USER_ID, required = false) String userIdHeader,
            @RequestHeader(value = UserContextHeaders.USER_ROLES, required = false) String rolesHeader,
            @PathVariable Long orderId
    ) {
        boolean admin = RequestHeaderUtils.isAdmin(rolesHeader);
        Long userId = RequestHeaderUtils.resolveUserId(userIdHeader, admin);
        return ApiResponse.ok(paymentService.getPaymentByOrderId(orderId, userId, admin));
    }

    @PostMapping("/{id}/mock-confirm")
    public ApiResponse<PaymentResponse> mockConfirm(
            @RequestHeader(value = UserContextHeaders.USER_ID, required = false) String userIdHeader,
            @RequestHeader(value = UserContextHeaders.USER_ROLES, required = false) String rolesHeader,
            @PathVariable Long id
    ) {
        boolean admin = RequestHeaderUtils.isAdmin(rolesHeader);
        Long userId = RequestHeaderUtils.resolveUserId(userIdHeader, admin);
        return ApiResponse.ok(paymentService.mockConfirm(id, userId, admin), "Xác nhận thanh toán thành công");
    }

    @PostMapping("/{id}/mock-fail")
    public ApiResponse<PaymentResponse> mockFail(
            @RequestHeader(value = UserContextHeaders.USER_ID, required = false) String userIdHeader,
            @RequestHeader(value = UserContextHeaders.USER_ROLES, required = false) String rolesHeader,
            @PathVariable Long id,
            @RequestBody(required = false) MockFailRequest request
    ) {
        boolean admin = RequestHeaderUtils.isAdmin(rolesHeader);
        Long userId = RequestHeaderUtils.resolveUserId(userIdHeader, admin);
        String reason = request != null ? request.reason() : null;
        return ApiResponse.ok(paymentService.mockFail(id, userId, admin, reason), "Đã đánh dấu thanh toán thất bại");
    }

    @PostMapping("/webhook")
    public ApiResponse<PaymentResponse> handlePayOSWebhook(@RequestBody PayOSWebhookRequest request) {
        return ApiResponse.ok(paymentService.handlePayOSWebhook(request), "Xử lý webhook PayOS thành công");
    }
}
