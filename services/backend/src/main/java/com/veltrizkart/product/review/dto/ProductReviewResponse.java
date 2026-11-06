package com.veltrizkart.product.review.dto;

import java.time.OffsetDateTime;
import com.veltrizkart.product.review.entity.ProductReview.ModerationStatus;

public record ProductReviewResponse(
        Long id,
        String reviewer,
        int rating,
        String body,
        OffsetDateTime createdAt,
        ModerationStatus moderationStatus) { }