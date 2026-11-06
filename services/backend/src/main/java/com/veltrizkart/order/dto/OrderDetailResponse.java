package com.veltrizkart.order.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import com.veltrizkart.order.entity.Order.OrderStatus;

public record OrderDetailResponse(
        Long id,
        OrderStatus status,
        BigDecimal totalAmount,
        BigDecimal commissionRate,
        BigDecimal commissionAmount,
        BigDecimal sellerPayout,
        String shippingAddress,
        List<OrderItemResponse> items,
        // Customer details for seller view
        String customerName,
        String customerEmail,
        String customerPhone,
        OffsetDateTime createdAt,
        String paymentStatus,
        String refundStatus,
        BigDecimal refundAmount,
        String refundFailureReason,
        BigDecimal courierPayoutAmount,
        CourierAssignmentDetailResponse courierDetails
) {
    // Compact constructor for backward compatibility (existing code that omits customer info)
    public OrderDetailResponse(Long id, OrderStatus status, BigDecimal totalAmount,
            BigDecimal commissionRate, BigDecimal commissionAmount, BigDecimal sellerPayout,
            String shippingAddress, List<OrderItemResponse> items) {
        this(id, status, totalAmount, commissionRate, commissionAmount, sellerPayout,
               shippingAddress, items, null, null, null, null, "PENDING", "NONE", null, null, null, null);
        }

        public OrderDetailResponse(Long id, OrderStatus status, BigDecimal totalAmount,
              BigDecimal commissionRate, BigDecimal commissionAmount, BigDecimal sellerPayout,
              String shippingAddress, List<OrderItemResponse> items, String customerName,
              String customerEmail, String customerPhone, OffsetDateTime createdAt) {
           this(id, status, totalAmount, commissionRate, commissionAmount, sellerPayout,
               shippingAddress, items, customerName, customerEmail, customerPhone, createdAt,
               "PENDING", "NONE", null, null, null, null);
    }
}
