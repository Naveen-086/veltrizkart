package com.veltrizkart.courier.dto;

import jakarta.validation.constraints.NotNull;

public record CourierAvailabilityRequest(@NotNull Boolean available) {
}
