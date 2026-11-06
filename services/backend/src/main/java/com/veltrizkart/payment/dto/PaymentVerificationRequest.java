package com.veltrizkart.payment.dto;

import jakarta.validation.constraints.NotBlank;

public record PaymentVerificationRequest(
        @NotBlank String providerOrderId,
        @NotBlank String providerPaymentId,
        @NotBlank String signature
) {
}