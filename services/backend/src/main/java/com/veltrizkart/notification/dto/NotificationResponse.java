package com.veltrizkart.notification.dto;

import java.time.OffsetDateTime;

import com.veltrizkart.notification.entity.Notification;

public record NotificationResponse(
        Long id,
        String type,
        String title,
        String message,
        String relatedType,
        String relatedId,
        OffsetDateTime readAt,
        OffsetDateTime createdAt) {

    public static NotificationResponse from(Notification notification) {
        return new NotificationResponse(
                notification.getId(),
                notification.getType(),
                notification.getTitle(),
                notification.getMessage(),
                notification.getRelatedType(),
                notification.getRelatedId(),
                notification.getReadAt(),
                notification.getCreatedAt());
    }
}
