package com.veltrizkart.courier.dto;

import java.time.OffsetDateTime;
import java.util.List;

public record CourierDeliveryResponse(
        Long assignmentId,
        Long orderId,
        String orderStatus,
        String sellerName,
        String sellerContactName,
        String sellerEmail,
        String pickupAddress,
        String pickupPhone,
        String customerName,
        String customerEmail,
        String deliveryAddress,
        String customerPhone,
        List<String> products,
        OffsetDateTime assignedAt,
        java.math.BigDecimal deliveryPayoutAmount,
        String sellerPayoutStatus,
        String courierPayoutStatus,
        boolean canConfirmCourierPayment,
        boolean courierPaymentConfirmed,
        boolean canPickup,
        boolean pickupConfirmed,
        OffsetDateTime pickedUpAt,
        boolean canMarkOutForDelivery,
        OffsetDateTime outForDeliveryAt,
        boolean canDeliver,
        boolean deliveryConfirmed,
        OffsetDateTime deliveredAt,
        String deliveryPhotoUrl) {
}
