package com.veltrizkart.courier.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CourierPartnerProfileRequest(
        @NotBlank @Size(max = 100) String firstName,
        @Size(max = 100) String lastName,
        @NotBlank @Size(max = 150) String businessName,
        @NotBlank @Size(max = 150) String contactName,
        @NotBlank @Size(max = 30) String phone,
        @NotBlank @Size(max = 500) String serviceAddress,
        @NotBlank @Size(max = 100) String serviceCity,
        @NotBlank @Size(max = 100) String serviceState) {
}
