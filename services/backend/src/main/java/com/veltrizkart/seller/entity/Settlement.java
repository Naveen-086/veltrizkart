package com.veltrizkart.seller.entity;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import com.veltrizkart.user.entity.User;

import jakarta.persistence.*;

@Entity
@Table(name = "settlements")
public class Settlement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seller_id", nullable = false)
    private Seller seller;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "settled_by_user_id", nullable = false)
    private User settledBy;

    @Column(name = "order_id")
    private Long orderId;

    @Column(name = "gross_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal grossAmount;

    @Column(name = "commission_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal commissionAmount;

    @Column(name = "net_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal netAmount;

    @Column(length = 1000)
    private String note;

    @Column(name = "settled_at", nullable = false)
    private OffsetDateTime settledAt;

    @Column(name = "payout_status", nullable = false, length = 30)
    private String payoutStatus = "PROCESSING";

    @Column(name = "transfer_id", length = 50, unique = true)
    private String transferId;

    @Column(name = "provider_transfer_id", length = 100)
    private String providerTransferId;

    @Column(name = "transfer_utr", length = 100)
    private String transferUtr;

    @Column(name = "failure_reason", length = 1000)
    private String failureReason;

    @Column(name = "courier_payout_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal courierPayoutAmount = BigDecimal.ZERO;

    @Column(name = "courier_payout_status", nullable = false, length = 30)
    private String courierPayoutStatus = "NOT_REQUIRED";

    @Column(name = "courier_transfer_id", length = 50, unique = true)
    private String courierTransferId;

    @Column(name = "courier_provider_transfer_id", length = 100)
    private String courierProviderTransferId;

    @Column(name = "courier_transfer_utr", length = 100)
    private String courierTransferUtr;

    @Column(name = "courier_failure_reason", length = 1000)
    private String courierFailureReason;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = OffsetDateTime.now();
        if (settledAt == null) settledAt = createdAt;
    }

    public Long getId() { return id; }
    public Seller getSeller() { return seller; }
    public void setSeller(Seller seller) { this.seller = seller; }
    public User getSettledBy() { return settledBy; }
    public void setSettledBy(User settledBy) { this.settledBy = settledBy; }
    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }
    public BigDecimal getGrossAmount() { return grossAmount; }
    public void setGrossAmount(BigDecimal grossAmount) { this.grossAmount = grossAmount; }
    public BigDecimal getCommissionAmount() { return commissionAmount; }
    public void setCommissionAmount(BigDecimal commissionAmount) { this.commissionAmount = commissionAmount; }
    public BigDecimal getNetAmount() { return netAmount; }
    public void setNetAmount(BigDecimal netAmount) { this.netAmount = netAmount; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public OffsetDateTime getSettledAt() { return settledAt; }
    public void setSettledAt(OffsetDateTime settledAt) { this.settledAt = settledAt; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public String getPayoutStatus() { return payoutStatus; }
    public void setPayoutStatus(String payoutStatus) { this.payoutStatus = payoutStatus; }
    public String getTransferId() { return transferId; }
    public void setTransferId(String transferId) { this.transferId = transferId; }
    public String getProviderTransferId() { return providerTransferId; }
    public void setProviderTransferId(String providerTransferId) { this.providerTransferId = providerTransferId; }
    public String getTransferUtr() { return transferUtr; }
    public void setTransferUtr(String transferUtr) { this.transferUtr = transferUtr; }
    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String failureReason) { this.failureReason = failureReason; }
    public BigDecimal getCourierPayoutAmount() { return courierPayoutAmount; }
    public void setCourierPayoutAmount(BigDecimal courierPayoutAmount) {
        this.courierPayoutAmount = courierPayoutAmount;
    }
    public String getCourierPayoutStatus() { return courierPayoutStatus; }
    public void setCourierPayoutStatus(String courierPayoutStatus) {
        this.courierPayoutStatus = courierPayoutStatus;
    }
    public String getCourierTransferId() { return courierTransferId; }
    public void setCourierTransferId(String courierTransferId) { this.courierTransferId = courierTransferId; }
    public String getCourierProviderTransferId() { return courierProviderTransferId; }
    public void setCourierProviderTransferId(String courierProviderTransferId) {
        this.courierProviderTransferId = courierProviderTransferId;
    }
    public String getCourierTransferUtr() { return courierTransferUtr; }
    public void setCourierTransferUtr(String courierTransferUtr) { this.courierTransferUtr = courierTransferUtr; }
    public String getCourierFailureReason() { return courierFailureReason; }
    public void setCourierFailureReason(String courierFailureReason) {
        this.courierFailureReason = courierFailureReason;
    }
}
