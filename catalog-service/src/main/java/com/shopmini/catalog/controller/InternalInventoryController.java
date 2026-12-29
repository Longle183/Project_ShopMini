package com.shopmini.catalog.controller;

import com.shopmini.catalog.dto.InternalVariantResponse;
import com.shopmini.catalog.dto.InventoryOperationRequest;
import com.shopmini.catalog.service.InventoryService;
import com.shopmini.common.dto.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal")
public class InternalInventoryController {

    private final InventoryService inventoryService;

    public InternalInventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping("/variants/{id}")
    public ApiResponse<InternalVariantResponse> getVariant(@PathVariable Long id) {
        return ApiResponse.ok(inventoryService.getInternalVariant(id));
    }

    @PostMapping("/inventory/reserve")
    public ApiResponse<Void> reserve(@Valid @RequestBody InventoryOperationRequest request) {
        inventoryService.reserve(request);
        return ApiResponse.ok(null, "Giữ chỗ tồn kho thành công");
    }

    @PostMapping("/inventory/confirm")
    public ApiResponse<Void> confirm(@Valid @RequestBody InventoryOperationRequest request) {
        inventoryService.confirm(request);
        return ApiResponse.ok(null, "Xác nhận trừ tồn kho thành công");
    }

    @PostMapping("/inventory/release")
    public ApiResponse<Void> release(@Valid @RequestBody InventoryOperationRequest request) {
        inventoryService.release(request);
        return ApiResponse.ok(null, "Hoàn trả giữ chỗ tồn kho thành công");
    }

    @PostMapping("/inventory/restock")
    public ApiResponse<Void> restock(@Valid @RequestBody InventoryOperationRequest request) {
        inventoryService.restock(request);
        return ApiResponse.ok(null, "Hoàn nhập tồn kho thành công");
    }
}
