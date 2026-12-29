package com.shopmini.catalog.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record InventoryOperationRequest(
        @NotNull(message = "orderId không được để trống")
        Long orderId,

        @NotEmpty(message = "Danh sách sản phẩm không được để trống")
        @Valid
        List<InventoryItemRequest> items
) {
}
