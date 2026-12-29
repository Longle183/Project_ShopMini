package com.shopmini.order.controller;

import com.shopmini.common.dto.ApiResponse;
import com.shopmini.common.security.UserContextHeaders;
import com.shopmini.order.dto.CancelOrderRequest;
import com.shopmini.order.dto.CreateOrderRequest;
import com.shopmini.order.dto.OrderResponse;
import com.shopmini.order.dto.PagedResponse;
import com.shopmini.order.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<OrderResponse> createOrder(
            @RequestHeader(value = UserContextHeaders.USER_ID, required = false) String userIdHeader,
            @Valid @RequestBody CreateOrderRequest request
    ) {
        Long userId = RequestHeaderUtils.requireUserId(userIdHeader);
        return ApiResponse.ok(orderService.createOrder(userId, request), "Tạo đơn hàng thành công");
    }

    @GetMapping
    public ApiResponse<PagedResponse<OrderResponse>> getUserOrders(
            @RequestHeader(value = UserContextHeaders.USER_ID, required = false) String userIdHeader,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        Long userId = RequestHeaderUtils.requireUserId(userIdHeader);
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        return ApiResponse.ok(orderService.getUserOrders(userId, PageRequest.of(safePage, safeSize)));
    }

    @GetMapping("/{id}")
    public ApiResponse<OrderResponse> getOrderById(
            @RequestHeader(value = UserContextHeaders.USER_ID, required = false) String userIdHeader,
            @RequestHeader(value = UserContextHeaders.USER_ROLES, required = false) String rolesHeader,
            @PathVariable Long id
    ) {
        Long userId = RequestHeaderUtils.requireUserId(userIdHeader);
        boolean admin = RequestHeaderUtils.isAdmin(rolesHeader);
        return ApiResponse.ok(orderService.getOrderById(id, userId, admin));
    }

    @PostMapping("/{id}/cancel")
    public ApiResponse<OrderResponse> cancelOrder(
            @RequestHeader(value = UserContextHeaders.USER_ID, required = false) String userIdHeader,
            @RequestHeader(value = UserContextHeaders.USER_ROLES, required = false) String rolesHeader,
            @PathVariable Long id,
            @RequestBody(required = false) CancelOrderRequest request
    ) {
        Long userId = RequestHeaderUtils.requireUserId(userIdHeader);
        boolean admin = RequestHeaderUtils.isAdmin(rolesHeader);
        String reason = request != null ? request.reason() : null;
        return ApiResponse.ok(orderService.cancelOrder(id, userId, admin, reason), "Hủy đơn hàng thành công");
    }
}
