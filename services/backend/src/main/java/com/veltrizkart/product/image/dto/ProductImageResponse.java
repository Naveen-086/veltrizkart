package com.veltrizkart.product.image.dto;

import java.time.OffsetDateTime;

import com.veltrizkart.product.image.entity.ProductImage.ImageStatus;

public record ProductImageResponse(
        Long id,
        Long productId,
        String originalUrl,
        String marketplaceUrl,
        ImageStatus status,
        String rejectionReason,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt,
        String productName,
        String sellerName,
        String sellerContact,
        String sellerEmail
) {
}
