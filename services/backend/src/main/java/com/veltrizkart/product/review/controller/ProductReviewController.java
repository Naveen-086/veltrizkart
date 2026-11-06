package com.veltrizkart.product.review.controller;

import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import com.veltrizkart.product.review.dto.ProductReviewRequest;
import com.veltrizkart.product.review.dto.ProductReviewResponse;
import com.veltrizkart.product.review.service.ProductReviewService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/products")
public class ProductReviewController {
    private final ProductReviewService reviewService;
    public ProductReviewController(ProductReviewService reviewService) { this.reviewService = reviewService; }
    @GetMapping("/{productId}/reviews")
    public ResponseEntity<List<ProductReviewResponse>> getReviews(@PathVariable Long productId) { return ResponseEntity.ok(reviewService.getForProduct(productId)); }

    @GetMapping("/{productId}/reviews/mine")
    public ResponseEntity<ProductReviewService.ReviewState> getMyReview(
            Authentication authentication,
            @PathVariable Long productId) {
        return ResponseEntity.ok(reviewService.getMyReview(authentication.getName(), productId));
    }

    @PostMapping("/{productId}/reviews")
    public ResponseEntity<ProductReviewResponse> addReview(Authentication authentication, @PathVariable Long productId, @Valid @RequestBody ProductReviewRequest request) {
        return ResponseEntity.status(201).body(reviewService.create(authentication.getName(), productId, request));
    }

    @PutMapping("/{productId}/reviews/{reviewId}")
    public ResponseEntity<ProductReviewResponse> updateReview(
            Authentication authentication,
            @PathVariable Long productId,
            @PathVariable Long reviewId,
            @Valid @RequestBody ProductReviewRequest request) {
        return ResponseEntity.ok(reviewService.update(authentication.getName(), productId, reviewId, request));
    }
}