package com.veltrizkart.product.review.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.veltrizkart.product.review.entity.ProductReview;
import com.veltrizkart.product.review.entity.ProductReview.ModerationStatus;

public interface ProductReviewRepository extends JpaRepository<ProductReview, Long> {
    List<ProductReview> findByProductIdAndModerationStatusOrderByCreatedAtDesc(
            Long productId, ModerationStatus moderationStatus);
    List<ProductReview> findByModerationStatusOrderByCreatedAtAsc(ModerationStatus moderationStatus);
    boolean existsByProductIdAndUserId(Long productId, Long userId);
    Optional<ProductReview> findByProductIdAndUserId(Long productId, Long userId);
    Optional<ProductReview> findByIdAndProductIdAndUserId(Long id, Long productId, Long userId);
}