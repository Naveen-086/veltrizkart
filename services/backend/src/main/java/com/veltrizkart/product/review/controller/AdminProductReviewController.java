package com.veltrizkart.product.review.controller;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.veltrizkart.product.review.entity.ProductReview.ModerationStatus;
import com.veltrizkart.product.review.service.ProductReviewService;
import com.veltrizkart.product.review.service.ProductReviewService.AdminReviewResponse;

@RestController
@RequestMapping("/api/admin/product-reviews")
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class AdminProductReviewController {
    private final ProductReviewService reviewService;

    public AdminProductReviewController(ProductReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping("/pending")
    public List<AdminReviewResponse> getPendingReviews() {
        return reviewService.getPendingReviews();
    }

    @PatchMapping("/{reviewId}/approve")
    public AdminReviewResponse approve(@PathVariable Long reviewId) {
        return reviewService.moderate(reviewId, ModerationStatus.APPROVED);
    }

    @PatchMapping("/{reviewId}/reject")
    public AdminReviewResponse reject(@PathVariable Long reviewId) {
        return reviewService.moderate(reviewId, ModerationStatus.REJECTED);
    }
}
