package com.veltrizkart.seller.dto;

import java.math.BigDecimal;

public class SellerRevenueResponse {
    private BigDecimal grossSales;
    private BigDecimal commissionPaid;
    private BigDecimal netEarnings;
    private BigDecimal pendingSettlement;
    private BigDecimal settledSettlement;

    public SellerRevenueResponse(BigDecimal grossSales, BigDecimal commissionPaid, BigDecimal netEarnings, BigDecimal pendingSettlement, BigDecimal settledSettlement) {
        this.grossSales = grossSales;
        this.commissionPaid = commissionPaid;
        this.netEarnings = netEarnings;
        this.pendingSettlement = pendingSettlement;
        this.settledSettlement = settledSettlement;
    }

    public BigDecimal getGrossSales() { return grossSales; }
    public void setGrossSales(BigDecimal grossSales) { this.grossSales = grossSales; }
    
    public BigDecimal getCommissionPaid() { return commissionPaid; }
    public void setCommissionPaid(BigDecimal commissionPaid) { this.commissionPaid = commissionPaid; }
    
    public BigDecimal getNetEarnings() { return netEarnings; }
    public void setNetEarnings(BigDecimal netEarnings) { this.netEarnings = netEarnings; }
    
    public BigDecimal getPendingSettlement() { return pendingSettlement; }
    public void setPendingSettlement(BigDecimal pendingSettlement) { this.pendingSettlement = pendingSettlement; }

    public BigDecimal getSettledSettlement() { return settledSettlement; }
    public void setSettledSettlement(BigDecimal settledSettlement) { this.settledSettlement = settledSettlement; }
}
