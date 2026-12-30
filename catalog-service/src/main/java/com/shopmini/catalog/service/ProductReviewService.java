package com.shopmini.catalog.service;

import com.shopmini.catalog.dto.CreateProductReviewRequest;
import com.shopmini.catalog.dto.PagedResponse;
import com.shopmini.catalog.dto.ProductReviewResponse;
import com.shopmini.catalog.dto.ProductReviewSummaryResponse;
import com.shopmini.catalog.entity.ProductReview;
import com.shopmini.catalog.repository.ProductRepository;
import com.shopmini.catalog.repository.ProductReviewRepository;
import com.shopmini.common.exception.AppException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ProductReviewService {

    private final ProductReviewRepository reviewRepository;
    private final ProductRepository productRepository;

    public ProductReviewService(
            ProductReviewRepository reviewRepository,
            ProductRepository productRepository
    ) {
        this.reviewRepository = reviewRepository;
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public ProductReviewSummaryResponse getProductReviews(Long productId, Integer ratingFilter, Boolean verifiedOnly) {
        if (!productRepository.existsById(productId)) {
            throw AppException.notFound("Không tìm thấy sản phẩm với mã: " + productId);
        }
        List<ProductReview> all = reviewRepository.findByProductIdOrderByCreatedAtDesc(productId);
        Map<Integer, Long> starCounts = new LinkedHashMap<>();
        for (int s = 5; s >= 1; s--) {
            starCounts.put(s, 0L);
        }

        long totalRating = 0;
        long perfSum = 0, perfCount = 0;
        long batSum = 0, batCount = 0;
        long qualSum = 0, qualCount = 0;

        for (ProductReview r : all) {
            int star = Math.min(5, Math.max(1, r.getRating()));
            starCounts.put(star, starCounts.get(star) + 1);
            totalRating += star;
            if (r.getPerformanceRating() != null) {
                perfSum += r.getPerformanceRating();
                perfCount++;
            }
            if (r.getBatteryRating() != null) {
                batSum += r.getBatteryRating();
                batCount++;
            }
            if (r.getQualityRating() != null) {
                qualSum += r.getQualityRating();
                qualCount++;
            }
        }

        double avg = all.isEmpty() ? 0.0 : roundOneDecimal((double) totalRating / all.size());
        double perfAvg = perfCount == 0 ? 0.0 : roundOneDecimal((double) perfSum / perfCount);
        double batAvg = batCount == 0 ? 0.0 : roundOneDecimal((double) batSum / batCount);
        double qualAvg = qualCount == 0 ? 0.0 : roundOneDecimal((double) qualSum / qualCount);

        List<ProductReviewResponse> filtered = all.stream()
                .filter(r -> ratingFilter == null || r.getRating() == ratingFilter)
                .filter(r -> verifiedOnly == null || !verifiedOnly || r.isVerifiedPurchase())
                .map(ProductReviewResponse::from)
                .toList();

        return new ProductReviewSummaryResponse(
                productId,
                avg,
                all.size(),
                starCounts,
                perfAvg,
                perfCount,
                batAvg,
                batCount,
                qualAvg,
                qualCount,
                filtered
        );
    }

    @Transactional
    public ProductReviewResponse createReview(
            Long productId,
            Long userId,
            String userEmail,
            CreateProductReviewRequest request
    ) {
        if (!productRepository.existsById(productId)) {
            throw AppException.notFound("Không tìm thấy sản phẩm với mã: " + productId);
        }
        ProductReview review = new ProductReview();
        review.setProductId(productId);
        review.setUserId(userId);
        review.setReviewerName(resolveDisplayName(request.reviewerName(), userEmail));
        review.setRating(request.rating());
        review.setPerformanceRating(request.performanceRating());
        review.setBatteryRating(request.batteryRating());
        review.setQualityRating(request.qualityRating());
        review.setComment(request.comment().trim());
        review.setVerifiedPurchase(true);
        return ProductReviewResponse.from(reviewRepository.save(review));
    }

    @Transactional(readOnly = true)
    public PagedResponse<ProductReviewResponse> getAllReviewsForAdmin(int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(100, Math.max(1, size));
        Page<ProductReview> result = reviewRepository
                .findAllByOrderByCreatedAtDesc(PageRequest.of(safePage, safeSize));
        return PagedResponse.from(result, ProductReviewResponse::from);
    }

    @Transactional
    public ProductReviewResponse replyToReview(Long reviewId, String reply) {
        ProductReview review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> AppException.notFound("Không tìm thấy đánh giá với mã: " + reviewId));
        review.setAdminReply(reply.trim());
        review.setRepliedAt(Instant.now());
        return ProductReviewResponse.from(reviewRepository.save(review));
    }

    @Transactional
    public void deleteReview(Long reviewId) {
        if (!reviewRepository.existsById(reviewId)) {
            throw AppException.notFound("Không tìm thấy đánh giá với mã: " + reviewId);
        }
        reviewRepository.deleteById(reviewId);
    }

    private String resolveDisplayName(String providedName, String email) {
        if (providedName != null && !providedName.isBlank()) {
            return providedName.trim();
        }
        if (email != null && email.contains("@")) {
            return email.substring(0, email.indexOf('@'));
        }
        return "Khách hàng Shop Mini";
    }

    private double roundOneDecimal(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
