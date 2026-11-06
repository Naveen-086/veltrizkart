package com.veltrizkart.commission.entity;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import jakarta.persistence.*;

@Entity
@Table(name = "platform_settings")
public class PlatformSetting {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "commission_rate", nullable = false, precision = 5, scale = 2) private BigDecimal commissionRate;
    @Column(name = "low_stock_threshold", nullable = false) private Integer lowStockThreshold = 5;
    @Column(name = "updated_at", nullable = false) private OffsetDateTime updatedAt;
    public BigDecimal getCommissionRate() { return commissionRate; }
    public void setCommissionRate(BigDecimal rate) { commissionRate = rate; }
    public Integer getLowStockThreshold() { return lowStockThreshold; }
    public void setLowStockThreshold(Integer threshold) { lowStockThreshold = threshold; }
}
