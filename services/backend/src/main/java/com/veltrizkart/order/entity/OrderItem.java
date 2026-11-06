package com.veltrizkart.order.entity;

import java.math.BigDecimal;
import com.veltrizkart.product.entity.Product;
import jakarta.persistence.*;

@Entity
@Table(name = "order_items")
public class OrderItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "order_id") private Order order;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "product_id") private Product product;
    @Column(name = "seller_id") private Long sellerId;
    @Column(name = "product_name", nullable = false, length = 200) private String productName;
    @Column(name = "unit_price", nullable = false, precision = 19, scale = 2) private BigDecimal unitPrice;
    @Column(nullable = false) private int quantity;
    @Column(name = "line_total", nullable = false, precision = 19, scale = 2) private BigDecimal lineTotal;

    @Column(name = "is_settled", nullable = false)
    private boolean isSettled = false;

    @Column(name = "settled_at")
    private java.time.LocalDateTime settledAt;

    @Column(name = "settlement_id")
    private Long settlementId;

    // Default constructor
    public OrderItem() {}

    // Constructor without id
    public OrderItem(Order order, Product product, int quantity, BigDecimal unitPrice, BigDecimal lineTotal) {
        this.order = order;
        this.product = product;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.lineTotal = lineTotal;
    }

    public void setOrder(Order order) { this.order = order; }
    public Order getOrder() { return order; }
    public void setProduct(Product product) { this.product = product; }
    public Product getProduct() { return product; }
    public Long getSellerId() { return sellerId; }
    public void setSellerId(Long sellerId) { this.sellerId = sellerId; }
    public String getProductName() { return productName; }
    public void setProductName(String name) { productName = name; }


    public BigDecimal getUnitPrice() { return unitPrice; }
    public void setUnitPrice(BigDecimal price) { unitPrice = price; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public BigDecimal getLineTotal() { return lineTotal; }
    public void setLineTotal(BigDecimal total) { lineTotal = total; }
    public boolean isSettled() { return isSettled; }
    public void setSettled(boolean settled) { isSettled = settled; }
    public java.time.LocalDateTime getSettledAt() { return settledAt; }
    public void setSettledAt(java.time.LocalDateTime settledAt) { this.settledAt = settledAt; }
    public Long getSettlementId() { return settlementId; }
    public void setSettlementId(Long settlementId) { this.settlementId = settlementId; }
}
