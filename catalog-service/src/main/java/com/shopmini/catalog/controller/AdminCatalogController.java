package com.shopmini.catalog.controller;

import com.shopmini.catalog.dto.BrandRequest;
import com.shopmini.catalog.dto.BrandResponse;
import com.shopmini.catalog.dto.CategoryRequest;
import com.shopmini.catalog.dto.CategoryResponse;
import com.shopmini.catalog.dto.ProductDetailResponse;
import com.shopmini.catalog.dto.ProductRequest;
import com.shopmini.catalog.dto.ProductVariantResponse;
import com.shopmini.catalog.dto.UpdateStockRequest;
import com.shopmini.catalog.service.CatalogService;
import com.shopmini.common.dto.ApiResponse;
import com.shopmini.common.exception.AppException;
import com.shopmini.common.security.UserContextHeaders;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminCatalogController {

    private final CatalogService catalogService;

    public AdminCatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    // --- Categories ---

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CategoryResponse> createCategory(
            @RequestHeader(value = UserContextHeaders.USER_ROLES, required = false) String roles,
            @Valid @RequestBody CategoryRequest request
    ) {
        requireAdmin(roles);
        return ApiResponse.ok(catalogService.createCategory(request), "Tạo danh mục thành công");
    }

    @PutMapping("/categories/{id}")
    public ApiResponse<CategoryResponse> updateCategory(
            @RequestHeader(value = UserContextHeaders.USER_ROLES, required = false) String roles,
            @PathVariable Long id,
            @Valid @RequestBody CategoryRequest request
    ) {
        requireAdmin(roles);
        return ApiResponse.ok(catalogService.updateCategory(id, request), "Cập nhật danh mục thành công");
    }

    @DeleteMapping("/categories/{id}")
    public ApiResponse<Void> deleteCategory(
            @RequestHeader(value = UserContextHeaders.USER_ROLES, required = false) String roles,
            @PathVariable Long id
    ) {
        requireAdmin(roles);
        catalogService.deleteCategory(id);
        return ApiResponse.ok(null, "Đã vô hiệu hóa danh mục");
    }

    // --- Brands ---

    @PostMapping("/brands")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<BrandResponse> createBrand(
            @RequestHeader(value = UserContextHeaders.USER_ROLES, required = false) String roles,
            @Valid @RequestBody BrandRequest request
    ) {
        requireAdmin(roles);
        return ApiResponse.ok(catalogService.createBrand(request), "Tạo thương hiệu thành công");
    }

    @PutMapping("/brands/{id}")
    public ApiResponse<BrandResponse> updateBrand(
            @RequestHeader(value = UserContextHeaders.USER_ROLES, required = false) String roles,
            @PathVariable Long id,
            @Valid @RequestBody BrandRequest request
    ) {
        requireAdmin(roles);
        return ApiResponse.ok(catalogService.updateBrand(id, request), "Cập nhật thương hiệu thành công");
    }

    @DeleteMapping("/brands/{id}")
    public ApiResponse<Void> deleteBrand(
            @RequestHeader(value = UserContextHeaders.USER_ROLES, required = false) String roles,
            @PathVariable Long id
    ) {
        requireAdmin(roles);
        catalogService.deleteBrand(id);
        return ApiResponse.ok(null, "Đã vô hiệu hóa thương hiệu");
    }

    // --- Products ---

    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ProductDetailResponse> createProduct(
            @RequestHeader(value = UserContextHeaders.USER_ROLES, required = false) String roles,
            @Valid @RequestBody ProductRequest request
    ) {
        requireAdmin(roles);
        return ApiResponse.ok(catalogService.createProduct(request), "Tạo sản phẩm thành công");
    }

    @PutMapping("/products/{id}")
    public ApiResponse<ProductDetailResponse> updateProduct(
            @RequestHeader(value = UserContextHeaders.USER_ROLES, required = false) String roles,
            @PathVariable Long id,
            @Valid @RequestBody ProductRequest request
    ) {
        requireAdmin(roles);
        return ApiResponse.ok(catalogService.updateProduct(id, request), "Cập nhật sản phẩm thành công");
    }

    @DeleteMapping("/products/{id}")
    public ApiResponse<Void> deleteProduct(
            @RequestHeader(value = UserContextHeaders.USER_ROLES, required = false) String roles,
            @PathVariable Long id
    ) {
        requireAdmin(roles);
        catalogService.deleteProduct(id);
        return ApiResponse.ok(null, "Đã vô hiệu hóa sản phẩm");
    }

    // --- Variant Stock ---

    @PatchMapping("/variants/{id}/stock")
    public ApiResponse<ProductVariantResponse> updateVariantStock(
            @RequestHeader(value = UserContextHeaders.USER_ROLES, required = false) String roles,
            @PathVariable Long id,
            @Valid @RequestBody UpdateStockRequest request
    ) {
        requireAdmin(roles);
        return ApiResponse.ok(
                catalogService.updateVariantStock(id, request.stockQuantity()),
                "Cập nhật tồn kho thành công"
        );
    }

    private void requireAdmin(String rolesHeader) {
        if (rolesHeader == null || rolesHeader.isBlank()) {
            throw AppException.forbidden("Bạn không có quyền thực hiện thao tác này");
        }
        boolean isAdmin = Arrays.stream(rolesHeader.split(","))
                .map(String::trim)
                .anyMatch(role -> "ADMIN".equalsIgnoreCase(role) || "ROLE_ADMIN".equalsIgnoreCase(role));
        if (!isAdmin) {
            throw AppException.forbidden("Bạn không có quyền quản trị để thực hiện thao tác này");
        }
    }
}
