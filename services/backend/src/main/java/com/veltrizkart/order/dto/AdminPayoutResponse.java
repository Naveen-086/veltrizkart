package com.veltrizkart.order.dto;

import java.math.BigDecimal;

public record AdminPayoutResponse(
    Long sellerId,
    String sellerName,
    String sellerEmail,
    BigDecimal totalSales,
    BigDecimal totalCommission,
    BigDecimal pendingPayout
) {}
