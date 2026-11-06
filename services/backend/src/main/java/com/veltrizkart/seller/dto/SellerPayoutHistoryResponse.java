package com.veltrizkart.seller.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class SellerPayoutHistoryResponse {
    private BigDecimal amountSettled;
    private LocalDateTime settledAt;

    public SellerPayoutHistoryResponse(BigDecimal amountSettled, LocalDateTime settledAt) {
        this.amountSettled = amountSettled;
        this.settledAt = settledAt;
    }

    public BigDecimal getAmountSettled() { return amountSettled; }
    public void setAmountSettled(BigDecimal amountSettled) { this.amountSettled = amountSettled; }

    public LocalDateTime getSettledAt() { return settledAt; }
    public void setSettledAt(LocalDateTime settledAt) { this.settledAt = settledAt; }
}
