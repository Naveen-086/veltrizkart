package com.veltrizkart.courier.dto;

import jakarta.validation.constraints.NotNull;

public record AdminCourierPartnerStatusRequest(@NotNull Boolean active) {
}
