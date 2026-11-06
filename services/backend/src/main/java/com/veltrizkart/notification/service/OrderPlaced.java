package com.veltrizkart.notification.service;

import java.math.BigDecimal;

public record OrderPlaced(
        Long orderId,
        String customerEmail,
        String customerName,
        BigDecimal amount,
        String shippingAddress,
        String trackingUrl) {
}
