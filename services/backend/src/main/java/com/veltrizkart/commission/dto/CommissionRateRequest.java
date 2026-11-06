package com.veltrizkart.commission.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

public record CommissionRateRequest(
        @NotNull
        @DecimalMin("0.00")
        @DecimalMax("100.00")
        BigDecimal commissionRate) {
}
