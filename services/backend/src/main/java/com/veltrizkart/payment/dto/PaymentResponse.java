package com.veltrizkart.payment.dto;

import java.math.BigDecimal;

import com.veltrizkart.payment.entity.Payment.PaymentStatus;

public record PaymentResponse(
        Long id,
        Long orderId,
        String provider,
        String providerOrderId,
        String paymentSessionId,
        PaymentStatus status,
        BigDecimal amount,
        String currency,
        String cashfreeMode
) {
}
