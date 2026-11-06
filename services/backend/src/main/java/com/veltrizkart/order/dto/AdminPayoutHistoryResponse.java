package com.veltrizkart.order.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class AdminPayoutHistoryResponse {
    private Long sellerId;
    private String sellerName;
    private String sellerEmail;
    private BigDecimal amount;
    private LocalDateTime settledAt;

    public AdminPayoutHistoryResponse() {
    }

    public AdminPayoutHistoryResponse(Long sellerId, String sellerName, String sellerEmail, BigDecimal amount, LocalDateTime settledAt) {
        this.sellerId = sellerId;
        this.sellerName = sellerName;
        this.sellerEmail = sellerEmail;
        this.amount = amount;
        this.settledAt = settledAt;
    }

    public Long getSellerId() {
        return sellerId;
    }

    public void setSellerId(Long sellerId) {
        this.sellerId = sellerId;
    }

    public String getSellerName() {
        return sellerName;
    }

    public void setSellerName(String sellerName) {
        this.sellerName = sellerName;
    }

    public String getSellerEmail() {
        return sellerEmail;
    }

    public void setSellerEmail(String sellerEmail) {
        this.sellerEmail = sellerEmail;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public LocalDateTime getSettledAt() {
        return settledAt;
    }

    public void setSettledAt(LocalDateTime settledAt) {
        this.settledAt = settledAt;
    }
}
