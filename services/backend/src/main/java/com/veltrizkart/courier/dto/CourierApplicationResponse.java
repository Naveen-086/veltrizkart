package com.veltrizkart.courier.dto;

import java.time.OffsetDateTime;

import com.veltrizkart.courier.entity.CourierApplication;

public record CourierApplicationResponse(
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
        String status,
        OffsetDateTime createdAt,
        boolean activationEmailSent) {

    public static CourierApplicationResponse from(CourierApplication application) {
        return from(application, false);
    }

    public static CourierApplicationResponse from(CourierApplication application, boolean activationEmailSent) {
        String lastName = application.getUser().getLastName();
        String applicantName = application.getUser().getFirstName()
                + (lastName == null || lastName.isBlank() ? "" : " " + lastName);
        return new CourierApplicationResponse(
                application.getId(),
                applicantName,
                application.getUser().getEmail(),
                application.getBusinessName(),
                application.getContactName(),
                application.getPhone(),
                application.getServiceAddress(),
                application.getServiceCity(),
                application.getServiceState(),
                application.getLatitude(),
                application.getLongitude(),
                application.getStatus().name(),
                application.getCreatedAt(),
                activationEmailSent);
    }
}
