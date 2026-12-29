package com.shopmini.order.controller;

import com.shopmini.common.dto.ApiResponse;
import com.shopmini.common.security.UserContextHeaders;
import com.shopmini.order.dto.OrderResponse;
import com.shopmini.order.dto.PagedResponse;
import com.shopmini.order.dto.UpdateOrderStatusRequest;
import com.shopmini.order.entity.OrderStatus;
import com.shopmini.order.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/orders")
public class AdminOrderController {

    private final OrderService orderService;

    public AdminOrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public ApiResponse<PagedResponse<OrderResponse>> getAllOrders(
            @RequestHeader(value = UserContextHeaders.USER_ROLES, required = false) String rolesHeader,
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        RequestHeaderUtils.requireAdmin(rolesHeader);
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        return ApiResponse.ok(orderService.getAdminOrders(status, PageRequest.of(safePage, safeSize)));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<OrderResponse> updateOrderStatus(
            @RequestHeader(value = UserContextHeaders.USER_ROLES, required = false) String rolesHeader,
            @PathVariable Long id,
            @Valid @RequestBody UpdateOrderStatusRequest request
    ) {
        RequestHeaderUtils.requireAdmin(rolesHeader);
        return ApiResponse.ok(
                orderService.updateOrderStatus(id, request.status(), request.reason()),
                "Cập nhật trạng thái đơn hàng thành công"
        );
    }
}
