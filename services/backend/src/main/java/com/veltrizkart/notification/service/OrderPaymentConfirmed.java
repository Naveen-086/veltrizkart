package com.veltrizkart.notification.service;

import java.math.BigDecimal;

public record OrderPaymentConfirmed(
        Long orderId,
        String customerEmail,
        String customerName,
        BigDecimal amount,
        String shippingAddress) {
}
