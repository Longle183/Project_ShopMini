package com.shopmini.catalog.controller;

import com.shopmini.catalog.dto.CreateProductReviewRequest;
import com.shopmini.catalog.dto.PagedResponse;
import com.shopmini.catalog.dto.ProductReviewResponse;
import com.shopmini.catalog.dto.ProductReviewSummaryResponse;
import com.shopmini.catalog.dto.ReplyProductReviewRequest;
import com.shopmini.catalog.service.ProductReviewService;
import com.shopmini.common.dto.ApiResponse;
import com.shopmini.common.exception.AppException;
import com.shopmini.common.security.UserContextHeaders;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;

@RestController
public class ProductReviewController {

    private final ProductReviewService reviewService;

    public ProductReviewController(ProductReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping("/api/v1/products/{productId}/reviews")
    public ApiResponse<ProductReviewSummaryResponse> getProductReviews(
            @PathVariable Long productId,
            @RequestParam(required = false) Integer rating,
            @RequestParam(required = false) Boolean verifiedOnly
    ) {
        return ApiResponse.ok(reviewService.getProductReviews(productId, rating, verifiedOnly));
    }

    @PostMapping("/api/v1/products/{productId}/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ProductReviewResponse> createReview(
            @PathVariable Long productId,
            @RequestHeader(value = UserContextHeaders.USER_ID, required = false) String userIdHeader,
            @RequestHeader(value = UserContextHeaders.USER_EMAIL, required = false) String userEmail,
            @Valid @RequestBody CreateProductReviewRequest request
    ) {
        Long userId = parseUserId(userIdHeader);
        return ApiResponse.ok(
                reviewService.createReview(productId, userId, userEmail, request),
                "Gửi đánh giá sản phẩm thành công"
        );
    }

    @GetMapping("/api/v1/admin/products/reviews")
    public ApiResponse<PagedResponse<ProductReviewResponse>> getAllReviewsForAdmin(
            @RequestHeader(value = UserContextHeaders.USER_ROLES, required = false) String rolesHeader,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "30") int size
    ) {
        requireAdmin(rolesHeader);
        return ApiResponse.ok(reviewService.getAllReviewsForAdmin(page, size));
    }

    @PostMapping("/api/v1/admin/products/reviews/{reviewId}/reply")
    public ApiResponse<ProductReviewResponse> replyToReview(
            @RequestHeader(value = UserContextHeaders.USER_ROLES, required = false) String rolesHeader,
            @PathVariable Long reviewId,
            @Valid @RequestBody ReplyProductReviewRequest request
    ) {
        requireAdmin(rolesHeader);
        return ApiResponse.ok(
                reviewService.replyToReview(reviewId, request.reply()),
                "Đã gửi phản hồi đánh giá"
        );
    }

    @DeleteMapping("/api/v1/admin/products/reviews/{reviewId}")
    public ApiResponse<Void> deleteReview(
            @RequestHeader(value = UserContextHeaders.USER_ROLES, required = false) String rolesHeader,
            @PathVariable Long reviewId
    ) {
        requireAdmin(rolesHeader);
        reviewService.deleteReview(reviewId);
        return ApiResponse.ok(null, "Đã xóa đánh giá");
    }

    private Long parseUserId(String userIdHeader) {
        if (userIdHeader == null || userIdHeader.isBlank()) {
            throw AppException.unauthorized("Vui lòng đăng nhập để gửi đánh giá");
        }
        try {
            return Long.parseLong(userIdHeader.trim());
        } catch (NumberFormatException ex) {
            throw AppException.unauthorized("Thông tin người dùng không hợp lệ");
        }
    }

    private void requireAdmin(String rolesHeader) {
        boolean isAdmin = rolesHeader != null && Arrays.stream(rolesHeader.split(","))
                .map(String::trim)
                .anyMatch(r -> r.equalsIgnoreCase("ADMIN") || r.equalsIgnoreCase("ROLE_ADMIN"));
        if (!isAdmin) {
            throw AppException.forbidden("Bạn không có quyền quản trị để thực hiện thao tác này");
        }
    }
}
