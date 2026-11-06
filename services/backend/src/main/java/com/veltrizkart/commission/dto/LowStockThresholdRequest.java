package com.veltrizkart.commission.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

public record LowStockThresholdRequest(
        @Min(value = 1, message = "Low stock threshold must be at least 1.")
        @Max(value = 10000, message = "Low stock threshold cannot exceed 10000.")
        int lowStockThreshold) {
}
