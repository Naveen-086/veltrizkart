package com.veltrizkart.customer.dto;

public record GeocodedAddressResponse(
        String addressLine1,
        String city,
        String state,
        String postalCode,
        String country,
        double latitude,
        double longitude) {
}
