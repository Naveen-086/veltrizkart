package com.veltrizkart.category.dto;

import java.time.OffsetDateTime;
import java.util.List;

public record CategoryResponse(
        Long id,
        Long parentId,
        String name,
        String slug,
        String description,
        String icon,
        boolean active,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt,
        List<CategoryResponse> children
) {
}
