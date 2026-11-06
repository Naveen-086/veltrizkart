package com.veltrizkart.payment.dto;

import java.math.BigDecimal;

import com.veltrizkart.payment.entity.Payment;

public record RefundResponse(
        Long orderId,
        Payment.PaymentStatus paymentStatus,
        Payment.RefundStatus refundStatus,
        BigDecimal refundAmount,
        String refundFailureReason,
        String providerRefundId
) {
    public static RefundResponse from(Payment payment) {
        return new RefundResponse(
                payment.getOrder().getId(),
                payment.getStatus(),
                payment.getRefundStatus(),
                payment.getRefundAmount(),
                payment.getRefundFailureReason(),
                payment.getProviderRefundId());
    }
}
