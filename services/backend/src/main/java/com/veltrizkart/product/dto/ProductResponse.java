package com.veltrizkart.product.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import com.veltrizkart.product.entity.Product.ProductStatus;

public record ProductResponse(
        Long id,
        Long sellerId,
        Long categoryId,
        String name,
        String slug,
        String description,
        BigDecimal price,
        ProductStatus status,
        boolean active,
        Integer quantity,
        List<String> imageUrls,
        String rejectionReason,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt,
        // Extra fields for frontend display
        String categoryName,
        String sellerName
) {
    // Backward-compat constructor without the extra fields
    public ProductResponse(Long id, Long sellerId, Long categoryId, String name, String slug,
            String description, BigDecimal price, ProductStatus status, boolean active,
            Integer quantity, List<String> imageUrls, String rejectionReason,
            OffsetDateTime createdAt, OffsetDateTime updatedAt) {
        this(id, sellerId, categoryId, name, slug, description, price, status, active,
             quantity, imageUrls, rejectionReason, createdAt, updatedAt, null, null);
    }
}
