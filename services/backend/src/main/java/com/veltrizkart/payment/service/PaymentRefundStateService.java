package com.veltrizkart.payment.service;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.veltrizkart.order.entity.Order;
import com.veltrizkart.payment.dto.RefundResponse;
import com.veltrizkart.payment.entity.Payment;
import com.veltrizkart.payment.entity.Payment.RefundStatus;
import com.veltrizkart.payment.repository.PaymentRepository;
import com.veltrizkart.notification.service.NotificationService;

@Service
public class PaymentRefundStateService {
    private final PaymentRepository paymentRepository;
    private final NotificationService notificationService;

    public PaymentRefundStateService(PaymentRepository paymentRepository, NotificationService notificationService) {
        this.paymentRepository = paymentRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public RefundCommand prepare(Long orderId) {
        Payment payment = paymentRepository.findByOrderIdForUpdate(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found"));
        if (payment.getOrder().getStatus() != Order.OrderStatus.CANCELLED) {
            throw new IllegalStateException("Only cancelled orders can be refunded");
        }
        if (payment.getStatus() == Payment.PaymentStatus.REFUNDED
                || payment.getRefundStatus() == RefundStatus.SUCCESS) {
            return command(payment, RefundAction.DONE);
        }
        if (payment.getStatus() != Payment.PaymentStatus.SUCCESS) {
            throw new IllegalStateException("Only successfully paid orders can be refunded");
        }
        if (!"CASHFREE".equals(payment.getProvider())) {
            throw new IllegalStateException("This payment was not made with Cashfree; refund it through its original payment provider");
        }
        if (payment.getProviderOrderId() == null || payment.getProviderOrderId().isBlank()) {
            throw new IllegalStateException("Cashfree order ID is missing, so this payment cannot be refunded automatically");
        }

        if (payment.getRefundStatus() == RefundStatus.REQUESTED
                || payment.getRefundStatus() == RefundStatus.FAILED) {
            payment.setRefundId("VK" + UUID.randomUUID().toString().replace("-", ""));
            payment.setRefundIdempotencyKey(UUID.randomUUID().toString());
            payment.setRefundAmount(payment.getAmount());
            payment.setRefundRequestedAt(OffsetDateTime.now());
            payment.setRefundCompletedAt(null);
            payment.setRefundFailureReason(null);
            payment.setRefundStatus(RefundStatus.PROCESSING);
            paymentRepository.saveAndFlush(payment);
            notificationService.refundChanged(payment);
            return command(payment, RefundAction.CREATE);
        }

        if (payment.getRefundStatus() == RefundStatus.PROCESSING) {
            return command(payment, RefundAction.RECONCILE);
        }
        throw new IllegalStateException("Refund has not been requested for this order");
    }

    @Transactional
    public RefundResponse updateProviderStatus(
            Long orderId, String refundId, String providerRefundId, RefundStatus status, String reason) {
        Payment payment = paymentRepository.findByOrderIdForUpdate(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found"));
        if (!refundId.equals(payment.getRefundId())) {
            throw new IllegalStateException("Cashfree refund ID does not match the active refund");
        }
        payment.setProviderRefundId(providerRefundId);
        payment.setRefundStatus(status);
        payment.setRefundFailureReason(reason);
        if (status == RefundStatus.SUCCESS) {
            payment.setStatus(Payment.PaymentStatus.REFUNDED);
            payment.setRefundCompletedAt(OffsetDateTime.now());
            payment.setRefundFailureReason(null);
        } else if (status == RefundStatus.FAILED) {
            payment.setRefundCompletedAt(null);
        }
        RefundStatus previousStatus = payment.getRefundStatus();
        Payment saved = paymentRepository.save(payment);
        if (previousStatus != status) {
            notificationService.refundChanged(saved);
        }
        return RefundResponse.from(saved);
    }

    @Transactional
    public RefundResponse recordUnconfirmed(Long orderId, String refundId, String reason) {
        Payment payment = paymentRepository.findByOrderIdForUpdate(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found"));
        if (!refundId.equals(payment.getRefundId())) {
            throw new IllegalStateException("Cashfree refund ID does not match the active refund");
        }
        payment.setRefundStatus(RefundStatus.PROCESSING);
        payment.setRefundFailureReason(reason);
        return RefundResponse.from(paymentRepository.save(payment));
    }

    @Transactional
    public RefundResponse recordRejected(Long orderId, String refundId, String reason) {
        return updateProviderStatus(orderId, refundId, null, RefundStatus.FAILED, reason);
    }

    @Transactional(readOnly = true)
    public RefundResponse getCurrent(Long orderId) {
        Payment payment = paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found"));
        return RefundResponse.from(payment);
    }

    private RefundCommand command(Payment payment, RefundAction action) {
        return new RefundCommand(
                payment.getOrder().getId(),
                payment.getProviderOrderId(),
                payment.getRefundId(),
                payment.getRefundIdempotencyKey(),
                payment.getRefundAmount(),
                action);
    }

    public enum RefundAction { CREATE, RECONCILE, DONE }

    public record RefundCommand(
            Long orderId,
            String providerOrderId,
            String refundId,
            String idempotencyKey,
            BigDecimal amount,
            RefundAction action) { }
}
