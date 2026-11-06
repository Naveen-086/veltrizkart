package com.veltrizkart.courier.entity;

import java.time.OffsetDateTime;
import java.math.BigDecimal;

import com.veltrizkart.order.entity.Order;
import com.veltrizkart.seller.entity.Seller;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "courier_assignments")
public class CourierAssignment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seller_id", nullable = false)
    private Seller seller;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "courier_partner_id")
    private CourierPartner courierPartner;

    @Column(name = "assigned_at", nullable = false)
    private OffsetDateTime assignedAt;

    @Column(name = "delivery_payout_amount", precision = 19, scale = 2)
    private BigDecimal deliveryPayoutAmount;

    @Column(name = "picked_up_at")
    private OffsetDateTime pickedUpAt;

    @Column(name = "out_for_delivery_at")
    private OffsetDateTime outForDeliveryAt;

    @Column(name = "delivered_at")
    private OffsetDateTime deliveredAt;

    @Column(name = "delivery_otp_hash", length = 64)
    private String deliveryOtpHash;

    @Column(name = "delivery_otp_attempts", nullable = false)
    private int deliveryOtpAttempts;

    @Column(name = "delivery_photo_url", length = 500)
    private String deliveryPhotoUrl;

    @PrePersist
    protected void onCreate() {
        assignedAt = OffsetDateTime.now();
    }

    public Long getId() { return id; }
    public Order getOrder() { return order; }
    public void setOrder(Order order) { this.order = order; }
    public Seller getSeller() { return seller; }
    public void setSeller(Seller seller) { this.seller = seller; }
    public CourierPartner getCourierPartner() { return courierPartner; }
    public void setCourierPartner(CourierPartner courierPartner) { this.courierPartner = courierPartner; }
    public OffsetDateTime getAssignedAt() { return assignedAt; }
    public BigDecimal getDeliveryPayoutAmount() { return deliveryPayoutAmount; }
    public void setDeliveryPayoutAmount(BigDecimal deliveryPayoutAmount) {
        this.deliveryPayoutAmount = deliveryPayoutAmount;
    }
    public OffsetDateTime getPickedUpAt() { return pickedUpAt; }
    public void setPickedUpAt(OffsetDateTime pickedUpAt) { this.pickedUpAt = pickedUpAt; }
    public OffsetDateTime getOutForDeliveryAt() { return outForDeliveryAt; }
    public void setOutForDeliveryAt(OffsetDateTime outForDeliveryAt) { this.outForDeliveryAt = outForDeliveryAt; }
    public OffsetDateTime getDeliveredAt() { return deliveredAt; }
    public void setDeliveredAt(OffsetDateTime deliveredAt) { this.deliveredAt = deliveredAt; }
    public String getDeliveryOtpHash() { return deliveryOtpHash; }
    public void setDeliveryOtpHash(String deliveryOtpHash) { this.deliveryOtpHash = deliveryOtpHash; }
    public int getDeliveryOtpAttempts() { return deliveryOtpAttempts; }
    public void setDeliveryOtpAttempts(int deliveryOtpAttempts) { this.deliveryOtpAttempts = deliveryOtpAttempts; }
    public String getDeliveryPhotoUrl() { return deliveryPhotoUrl; }
    public void setDeliveryPhotoUrl(String deliveryPhotoUrl) { this.deliveryPhotoUrl = deliveryPhotoUrl; }
}
