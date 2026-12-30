package com.shopmini.catalog.dto;

import com.shopmini.catalog.entity.ProductReview;

import java.time.Instant;

public record ProductReviewResponse(
        Long id,
        Long productId,
        Long userId,
        String reviewerName,
        int rating,
        Integer performanceRating,
        Integer batteryRating,
        Integer qualityRating,
        String comment,
        boolean verifiedPurchase,
        String adminReply,
        Instant repliedAt,
        Instant createdAt
) {
    public static ProductReviewResponse from(ProductReview review) {
        return new ProductReviewResponse(
                review.getId(),
                review.getProductId(),
                review.getUserId(),
                review.getReviewerName(),
                review.getRating(),
                review.getPerformanceRating(),
                review.getBatteryRating(),
                review.getQualityRating(),
                review.getComment(),
                review.isVerifiedPurchase(),
                review.getAdminReply(),
                review.getRepliedAt(),
                review.getCreatedAt()
        );
    }
}
