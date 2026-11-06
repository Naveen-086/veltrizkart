package com.veltrizkart.courier.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CourierPartnerRegistrationRequest(
        @NotBlank @Size(max = 100) String firstName,
        @Size(max = 100) String lastName,
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(min = 8, max = 100) String password,
        @Size(max = 150) String businessName,
        @Size(max = 150) String contactName,
        @NotBlank @Size(max = 30) String phone,
        @NotBlank @Size(max = 500) String serviceAddress,
        @NotBlank @Size(max = 100) String serviceCity,
        @NotBlank @Size(max = 100) String serviceState,
        @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
        @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude) {
}
