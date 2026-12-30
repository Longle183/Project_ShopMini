package com.shopmini.catalog.dto;

import java.util.List;
import java.util.Map;

public record ProductReviewSummaryResponse(
        Long productId,
        double averageRating,
        long totalReviews,
        Map<Integer, Long> starCounts,
        double performanceAvg,
        long performanceCount,
        double batteryAvg,
        long batteryCount,
        double qualityAvg,
        long qualityCount,
        List<ProductReviewResponse> reviews
) {
}
