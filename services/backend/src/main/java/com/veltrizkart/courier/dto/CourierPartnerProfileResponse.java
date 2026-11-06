package com.veltrizkart.courier.dto;

public record CourierPartnerProfileResponse(
        Long id,
        String firstName,
        String lastName,
        String email,
        String businessName,
        String contactName,
        String phone,
        String serviceAddress,
        String serviceCity,
        String serviceState) {
}
