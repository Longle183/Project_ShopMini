package com.shopmini.order.dto;

import com.shopmini.order.entity.Order;
import com.shopmini.order.entity.OrderStatus;
import com.shopmini.order.entity.PaymentMethod;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(
        Long id,
        String orderCode,
        Long userId,
        OrderStatus status,
        PaymentMethod paymentMethod,
        BigDecimal subtotal,
        BigDecimal discountAmount,
        BigDecimal finalAmount,
        String couponCode,
        String shippingName,
        String shippingPhone,
        String shippingAddress,
        String note,
        String cancelReason,
        Long paymentId,
        String paymentStatus,
        String paymentUrl,
        List<OrderItemResponse> items,
        Instant createdAt,
        Instant updatedAt
) {
    public static OrderResponse from(Order order) {
        List<OrderItemResponse> itemResponses = order.getItems().stream()
                .map(OrderItemResponse::from)
                .toList();
        return new OrderResponse(
                order.getId(),
                order.getOrderCode(),
                order.getUserId(),
                order.getStatus(),
                order.getPaymentMethod(),
                order.getSubtotal(),
                order.getDiscountAmount(),
                order.getFinalAmount(),
                order.getCouponCode(),
                order.getShippingName(),
                order.getShippingPhone(),
                order.getShippingAddress(),
                order.getNote(),
                order.getCancelReason(),
                order.getPaymentId(),
                order.getPaymentStatus(),
                order.getPaymentUrl(),
                itemResponses,
                order.getCreatedAt(),
                order.getUpdatedAt()
        );
    }
}
