package com.shopmini.catalog.controller;

import com.shopmini.catalog.dto.BrandResponse;
import com.shopmini.catalog.dto.CategoryResponse;
import com.shopmini.catalog.dto.PagedResponse;
import com.shopmini.catalog.dto.ProductDetailResponse;
import com.shopmini.catalog.dto.ProductSummaryResponse;
import com.shopmini.catalog.service.CatalogService;
import com.shopmini.common.dto.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class CatalogController {

    private final CatalogService catalogService;

    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping("/categories")
    public ApiResponse<List<CategoryResponse>> getCategories() {
        return ApiResponse.ok(catalogService.getActiveCategories());
    }

    @GetMapping("/brands")
    public ApiResponse<List<BrandResponse>> getBrands() {
        return ApiResponse.ok(catalogService.getActiveBrands());
    }

    @GetMapping("/products")
    public ApiResponse<PagedResponse<ProductSummaryResponse>> getProducts(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long brandId,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        return ApiResponse.ok(catalogService.searchProducts(
                keyword, categoryId, brandId, minPrice, maxPrice, page, size
        ));
    }

    @GetMapping("/products/{id}")
    public ApiResponse<ProductDetailResponse> getProductDetail(@PathVariable Long id) {
        return ApiResponse.ok(catalogService.getProductDetail(id));
    }
}
