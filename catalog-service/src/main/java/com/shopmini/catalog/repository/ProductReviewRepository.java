package com.shopmini.catalog.repository;

import com.shopmini.catalog.entity.ProductReview;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface ProductReviewRepository extends JpaRepository<ProductReview, Long> {

    List<ProductReview> findByProductIdOrderByCreatedAtDesc(Long productId);

    Page<ProductReview> findAllByOrderByCreatedAtDesc(Pageable pageable);

    @Query("SELECT r.productId, AVG(r.rating), COUNT(r.id) FROM ProductReview r WHERE r.productId IN :productIds GROUP BY r.productId")
    List<Object[]> aggregateRatingsByProductIds(@Param("productIds") Collection<Long> productIds);
}
