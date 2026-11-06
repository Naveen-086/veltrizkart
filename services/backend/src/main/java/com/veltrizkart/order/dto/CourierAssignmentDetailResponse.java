package com.veltrizkart.order.dto;

import java.time.OffsetDateTime;

public record CourierAssignmentDetailResponse(
        String contactName,
        String businessName,
        String phone,
        String email,
        String serviceAddress,
        OffsetDateTime pickedUpAt,
        OffsetDateTime outForDeliveryAt,
        OffsetDateTime deliveredAt) {
}
