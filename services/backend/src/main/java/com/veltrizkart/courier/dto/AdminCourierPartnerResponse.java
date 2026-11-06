package com.veltrizkart.courier.dto;

import java.time.OffsetDateTime;

import com.veltrizkart.courier.entity.CourierPartner;

public record AdminCourierPartnerResponse(
        Long id,
        String applicantName,
        String email,
        String businessName,
        String contactName,
        String phone,
        String serviceAddress,
        String serviceCity,
        String serviceState,
        Double latitude,
        Double longitude,
        boolean active,
        boolean available,
        OffsetDateTime createdAt) {

    public static AdminCourierPartnerResponse from(CourierPartner partner) {
        var user = partner.getUser();
        String lastName = user.getLastName();
        String applicantName = user.getFirstName()
                + (lastName == null || lastName.isBlank() ? "" : " " + lastName);
        return new AdminCourierPartnerResponse(
                partner.getId(),
                applicantName,
                user.getEmail(),
                partner.getBusinessName(),
                partner.getContactName(),
                partner.getPhone(),
                partner.getServiceAddress(),
                partner.getServiceCity(),
                partner.getServiceState(),
                partner.getLatitude(),
                partner.getLongitude(),
                partner.isActive(),
                partner.isAvailable(),
                partner.getCreatedAt());
    }
}
