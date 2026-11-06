package com.veltrizkart.order.dto;
import java.math.BigDecimal;
import com.veltrizkart.order.entity.Order.OrderStatus;
public record OrderResponse(Long id, OrderStatus status, BigDecimal totalAmount,
	BigDecimal commissionRate, BigDecimal commissionAmount, BigDecimal sellerPayout) { }
