package com.veltrizkart.order.dto;

import java.math.BigDecimal;

public class AdminRevenueResponse {
    
    private BigDecimal totalSales;
    private BigDecimal totalCommission;
    private BigDecimal pendingPayouts;
    private BigDecimal settledPayouts;

    public AdminRevenueResponse() {}

    public AdminRevenueResponse(BigDecimal totalSales, BigDecimal totalCommission, BigDecimal pendingPayouts, BigDecimal settledPayouts) {
        this.totalSales = totalSales;
        this.totalCommission = totalCommission;
        this.pendingPayouts = pendingPayouts;
        this.settledPayouts = settledPayouts;
    }

    public BigDecimal getTotalSales() {
        return totalSales;
    }

    public void setTotalSales(BigDecimal totalSales) {
        this.totalSales = totalSales;
    }

    public BigDecimal getTotalCommission() {
        return totalCommission;
    }

    public void setTotalCommission(BigDecimal totalCommission) {
        this.totalCommission = totalCommission;
    }

    public BigDecimal getPendingPayouts() {
        return pendingPayouts;
    }

    public void setPendingPayouts(BigDecimal pendingPayouts) {
        this.pendingPayouts = pendingPayouts;
    }

    public BigDecimal getSettledPayouts() {
        return settledPayouts;
    }

    public void setSettledPayouts(BigDecimal settledPayouts) {
        this.settledPayouts = settledPayouts;
    }
}
