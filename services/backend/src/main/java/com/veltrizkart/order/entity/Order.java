package com.veltrizkart.order.entity;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import com.veltrizkart.customer.entity.Address;
import com.veltrizkart.user.entity.User;
import jakarta.persistence.*;

@Entity
@Table(name = "orders")
public class Order {
    public enum OrderStatus { PLACED, CONFIRMED, PACKING, READY_FOR_PICKUP, SHIPPED, OUT_FOR_DELIVERY, DELIVERED, CANCELLED }
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "user_id") private User user;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "shipping_address_id") private Address shippingAddress;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private OrderStatus status = OrderStatus.PLACED;
    @Column(name = "total_amount", nullable = false, precision = 19, scale = 2) private BigDecimal totalAmount;
    @Column(name = "commission_rate", nullable = false, precision = 5, scale = 2) private BigDecimal commissionRate;
    @Column(name = "commission_amount", nullable = false, precision = 19, scale = 2) private BigDecimal commissionAmount;
    @Column(name = "seller_payout", nullable = false, precision = 19, scale = 2) private BigDecimal sellerPayout;
    @Column(name = "created_at", nullable = false) private OffsetDateTime createdAt;
    @Column(name = "updated_at", nullable = false) private OffsetDateTime updatedAt;
    @PrePersist protected void onCreate() { createdAt = OffsetDateTime.now(); updatedAt = createdAt; }
    @PreUpdate protected void onUpdate() { updatedAt = OffsetDateTime.now(); }
    public Long getId() { return id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public Address getShippingAddress() { return shippingAddress; }
    public void setShippingAddress(Address address) { shippingAddress = address; }
    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal amount) { totalAmount = amount; }
    public BigDecimal getCommissionRate() { return commissionRate; }
    public void setCommissionRate(BigDecimal rate) { commissionRate = rate; }
    public BigDecimal getCommissionAmount() { return commissionAmount; }
    public void setCommissionAmount(BigDecimal amount) { commissionAmount = amount; }
    public BigDecimal getSellerPayout() { return sellerPayout; }
    public void setSellerPayout(BigDecimal amount) { sellerPayout = amount; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
}
