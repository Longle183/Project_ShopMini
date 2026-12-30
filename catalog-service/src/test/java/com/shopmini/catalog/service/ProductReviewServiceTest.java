package com.shopmini.catalog.service;

import com.shopmini.catalog.dto.CreateProductReviewRequest;
import com.shopmini.catalog.dto.ProductReviewResponse;
import com.shopmini.catalog.dto.ProductReviewSummaryResponse;
import com.shopmini.catalog.entity.ProductReview;
import com.shopmini.catalog.repository.ProductRepository;
import com.shopmini.catalog.repository.ProductReviewRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductReviewServiceTest {

    @Mock
    private ProductReviewRepository reviewRepository;

    @Mock
    private ProductRepository productRepository;

    private ProductReviewService reviewService;

    @BeforeEach
    void setUp() {
        reviewService = new ProductReviewService(reviewRepository, productRepository);
    }

    @Test
    void getProductReviews_computesSummaryAndFiltersByStar() {
        when(productRepository.existsById(1L)).thenReturn(true);

        ProductReview r1 = review(1L, 5, 5, 5, 5, "Sản phẩm rất tuyệt vời, đóng gói kỹ!");
        ProductReview r2 = review(2L, 4, 4, 4, 5, "Dùng ổn, giao hàng nhanh 2 giờ.");
        when(reviewRepository.findByProductIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(r1, r2));

        ProductReviewSummaryResponse summary = reviewService.getProductReviews(1L, 5, null);

        assertThat(summary.averageRating()).isEqualTo(4.5);
        assertThat(summary.totalReviews()).isEqualTo(2);
        assertThat(summary.starCounts().get(5)).isEqualTo(1L);
        assertThat(summary.starCounts().get(4)).isEqualTo(1L);
        assertThat(summary.performanceAvg()).isEqualTo(4.5);
        assertThat(summary.reviews()).hasSize(1);
        assertThat(summary.reviews().get(0).rating()).isEqualTo(5);
    }

    @Test
    void createAndReplyReview_persistsFields() {
        when(productRepository.existsById(1L)).thenReturn(true);
        when(reviewRepository.save(any(ProductReview.class))).thenAnswer(inv -> {
            ProductReview saved = inv.getArgument(0);
            if (saved.getId() == null) saved.setId(10L);
            if (saved.getCreatedAt() == null) saved.setCreatedAt(Instant.now());
            return saved;
        });

        ProductReviewResponse created = reviewService.createReview(
                1L,
                2L,
                "customer@shopmini.local",
                new CreateProductReviewRequest(5, 5, 5, 5, "Máy mượt, pin trâu, rất đáng tiền!", "Nguyễn Văn Khách")
        );
        assertThat(created.id()).isEqualTo(10L);
        assertThat(created.reviewerName()).isEqualTo("Nguyễn Văn Khách");

        ProductReview entity = review(10L, 5, 5, 5, 5, created.comment());
        when(reviewRepository.findById(10L)).thenReturn(Optional.of(entity));
        ProductReviewResponse replied = reviewService.replyToReview(10L, "Shop Mini cảm ơn bạn đã ủng hộ!");
        assertThat(replied.adminReply()).isEqualTo("Shop Mini cảm ơn bạn đã ủng hộ!");
        assertThat(replied.repliedAt()).isNotNull();
    }

    private ProductReview review(Long id, int rating, int perf, int bat, int qual, String comment) {
        ProductReview r = new ProductReview();
        r.setId(id);
        r.setProductId(1L);
        r.setUserId(2L);
        r.setReviewerName("Nguyễn Văn A");
        r.setRating(rating);
        r.setPerformanceRating(perf);
        r.setBatteryRating(bat);
        r.setQualityRating(qual);
        r.setComment(comment);
        r.setVerifiedPurchase(true);
        r.setCreatedAt(Instant.now());
        return r;
    }
}
