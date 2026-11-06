package com.veltrizkart.payment.dto;

import jakarta.validation.constraints.NotBlank;

public record PaymentInitializationRequest(@NotBlank String providerOrderId) {
}