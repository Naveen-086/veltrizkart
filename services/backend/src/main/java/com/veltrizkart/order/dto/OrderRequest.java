package com.veltrizkart.order.dto;
import jakarta.validation.constraints.NotNull;
public record OrderRequest(@NotNull Long shippingAddressId) { }
