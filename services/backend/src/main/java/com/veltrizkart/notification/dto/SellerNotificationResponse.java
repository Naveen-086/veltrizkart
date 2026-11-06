package com.veltrizkart.notification.dto;

import java.time.OffsetDateTime;

import com.veltrizkart.notification.entity.SellerNotification;

public record SellerNotificationResponse(
        Long id,
        Long orderId,
        String title,
        String message,
        String emailStatus,
        String emailError,
        boolean read,
        OffsetDateTime createdAt
) {
    public static SellerNotificationResponse from(SellerNotification notification) {
        return new SellerNotificationResponse(
                notification.getId(),
                notification.getOrder().getId(),
                notification.getTitle(),
                notification.getMessage(),
                notification.getEmailStatus().name(),
                notification.getEmailError(),
                notification.getReadAt() != null,
                notification.getCreatedAt());
    }
}
