package com.veltrizkart.product.image.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProductImageReviewRequest(
        @Size(max = 1000) String marketplaceUrl,
        @Size(max = 1000) String rejectionReason
) {
}
