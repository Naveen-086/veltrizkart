package com.veltrizkart.courier.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record CourierActivationRequest(
        @NotBlank @Email String email) {
}
