package com.veltrizkart.payment.entity;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import com.veltrizkart.order.entity.Order;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "payments")
public class Payment {
    public enum PaymentStatus { PENDING, SUCCESS, FAILED, REFUNDED }
    public enum RefundStatus { NONE, REQUESTED, PROCESSING, SUCCESS, FAILED }
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @OneToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "order_id", nullable = false, unique = true) private Order order;
    @Column(nullable = false, length = 30) private String provider = "CASHFREE";
    @Column(name = "provider_payment_id") private String providerPaymentId;
    @Column(name = "provider_order_id") private String providerOrderId;
    @Column(name = "provider_session_id") private String providerSessionId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private PaymentStatus status = PaymentStatus.PENDING;
    @Enumerated(EnumType.STRING) @Column(name = "refund_status", nullable = false, length = 30) private RefundStatus refundStatus = RefundStatus.NONE;
    @Column(name = "refund_id", length = 100) private String refundId;
    @Column(name = "refund_idempotency_key", length = 36) private String refundIdempotencyKey;
    @Column(name = "provider_refund_id", length = 100) private String providerRefundId;
    @Column(name = "refund_amount", precision = 19, scale = 2) private BigDecimal refundAmount;
    @Column(name = "refund_failure_reason", length = 1000) private String refundFailureReason;
    @Column(name = "refund_requested_at") private OffsetDateTime refundRequestedAt;
    @Column(name = "refund_completed_at") private OffsetDateTime refundCompletedAt;
    @Column(nullable = false, precision = 19, scale = 2) private BigDecimal amount;
    @Column(name = "verified_at") private OffsetDateTime verifiedAt;
    @Column(name = "created_at", nullable = false) private OffsetDateTime createdAt;
    @Column(name = "updated_at", nullable = false) private OffsetDateTime updatedAt;
    @PrePersist protected void onCreate() { createdAt = OffsetDateTime.now(); updatedAt = createdAt; }
    @PreUpdate protected void onUpdate() { updatedAt = OffsetDateTime.now(); }
    public Long getId() { return id; }
    public Order getOrder() { return order; }
    public void setOrder(Order order) { this.order = order; }
    public String getProvider() { return provider; }
    public PaymentStatus getStatus() { return status; }
    public void setStatus(PaymentStatus status) { this.status = status; }
    public RefundStatus getRefundStatus() { return refundStatus; }
    public void setRefundStatus(RefundStatus refundStatus) { this.refundStatus = refundStatus; }
    public String getRefundId() { return refundId; }
    public void setRefundId(String refundId) { this.refundId = refundId; }
    public String getRefundIdempotencyKey() { return refundIdempotencyKey; }
    public void setRefundIdempotencyKey(String refundIdempotencyKey) { this.refundIdempotencyKey = refundIdempotencyKey; }
    public String getProviderRefundId() { return providerRefundId; }
    public void setProviderRefundId(String providerRefundId) { this.providerRefundId = providerRefundId; }
    public BigDecimal getRefundAmount() { return refundAmount; }
    public void setRefundAmount(BigDecimal refundAmount) { this.refundAmount = refundAmount; }
    public String getRefundFailureReason() { return refundFailureReason; }
    public void setRefundFailureReason(String refundFailureReason) { this.refundFailureReason = refundFailureReason; }
    public OffsetDateTime getRefundRequestedAt() { return refundRequestedAt; }
    public void setRefundRequestedAt(OffsetDateTime refundRequestedAt) { this.refundRequestedAt = refundRequestedAt; }
    public OffsetDateTime getRefundCompletedAt() { return refundCompletedAt; }
    public void setRefundCompletedAt(OffsetDateTime refundCompletedAt) { this.refundCompletedAt = refundCompletedAt; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getProviderPaymentId() { return providerPaymentId; }
    public void setProviderPaymentId(String id) { providerPaymentId = id; }
    public String getProviderOrderId() { return providerOrderId; }
    public void setProviderOrderId(String id) { providerOrderId = id; }
    public String getProviderSessionId() { return providerSessionId; }
    public void setProviderSessionId(String id) { providerSessionId = id; }
    public void setProvider(String provider) { this.provider = provider; }
    public OffsetDateTime getVerifiedAt() { return verifiedAt; }
    public void setVerifiedAt(OffsetDateTime verifiedAt) { this.verifiedAt = verifiedAt; }
}
