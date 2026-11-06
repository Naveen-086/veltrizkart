package com.veltrizkart.customer.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.veltrizkart.customer.dto.GeocodedAddressResponse;

import tools.jackson.databind.json.JsonMapper;

class AddressGeocodingServiceTest {
    private AddressGeocodingService geocodingService;

    @BeforeEach
    void setUp() {
        geocodingService = new AddressGeocodingService("test-key");
    }

    @Test
    void mapsCoordinatesAndAddressEvenWhenCityOrStateIsUnavailable() throws Exception {
        var feature = JsonMapper.builder().build().readTree("""
                {
                  "properties": {
                    "lat": 12.9716,
                    "lon": 77.5946,
                    "formatted": "Bengaluru, India",
                    "country": "India"
                  }
                }
                """);

        GeocodedAddressResponse address = geocodingService.mapFeature(feature);

        assertEquals("Bengaluru, India", address.addressLine1());
        assertEquals("", address.city());
        assertEquals("", address.state());
        assertEquals(12.9716, address.latitude());
        assertEquals(77.5946, address.longitude());
    }

    @Test
    void usesCountyWhenGeoapifyDoesNotReturnACity() throws Exception {
        var feature = JsonMapper.builder().build().readTree("""
                {
                  "properties": {
                    "lat": 12.9716,
                    "lon": 77.5946,
                    "address_line1": "Bengaluru",
                    "county": "Bengaluru Urban",
                    "state": "Karnataka"
                  }
                }
                """);

        GeocodedAddressResponse address = geocodingService.mapFeature(feature);

        assertEquals("Bengaluru Urban", address.city());
        assertEquals("Karnataka", address.state());
    }

    @Test
    void selectsTheMostCompleteGeoapifyResultInsteadOfTheFirst() throws Exception {
        var features = JsonMapper.builder().build().readTree("""
                [
                  {
                    "properties": {
                      "lat": 12.9716,
                      "lon": 77.5946,
                      "formatted": "Less accurate but complete",
                      "city": "Wrong City",
                      "state": "Wrong State",
                      "postcode": "000000",
                      "country": "India",
                      "rank": {"confidence": 0.4}
                    }
                  },
                  {
                    "properties": {
                      "lat": 12.9717,
                      "lon": 77.5947,
                      "address_line1": "MG Road",
                      "city": "Bengaluru",
                      "state": "Karnataka",
                      "postcode": "560001",
                      "country": "India",
                      "rank": {"confidence": 0.95}
                    }
                  }
                ]
                """);

        var selected = geocodingService.selectBestFeature(features);
        GeocodedAddressResponse address = geocodingService.mapFeature(selected);

        assertEquals("MG Road", address.addressLine1());
        assertEquals("Bengaluru", address.city());
        assertEquals("Karnataka", address.state());
        assertEquals("560001", address.postalCode());
    }

    @Test
    void fillsMissingAddressComponentsFromReverseLookup() {
        GeocodedAddressResponse forward = new GeocodedAddressResponse(
                "MG Road", "", "", "", "India", 12.9716, 77.5946);
        GeocodedAddressResponse reverse = new GeocodedAddressResponse(
                "MG Road, Bengaluru", "Bengaluru", "Karnataka", "560001", "India", 12.9716, 77.5946);

        GeocodedAddressResponse merged = geocodingService.mergeMissingComponents(forward, reverse);

        assertEquals("MG Road", merged.addressLine1());
        assertEquals("Bengaluru", merged.city());
        assertEquals("Karnataka", merged.state());
        assertEquals("560001", merged.postalCode());
        assertEquals(12.9716, merged.latitude());
        assertEquals(77.5946, merged.longitude());
    }

    @Test
    void cityLevelReverseLookupProvidesCanonicalCityAndState() {
        GeocodedAddressResponse detailed = new GeocodedAddressResponse(
                "Some Street", "A nearby locality", "", "", "India", 13.0827, 80.2707);
        GeocodedAddressResponse cityLevel = new GeocodedAddressResponse(
                "Chennai", "Chennai", "Tamil Nadu", "", "India", 13.0827, 80.2707);

        GeocodedAddressResponse merged = geocodingService.mergeMissingComponents(detailed, cityLevel);

        assertEquals("Some Street", merged.addressLine1());
        assertEquals("Chennai", merged.city());
        assertEquals("Tamil Nadu", merged.state());
    }

    @Test
    void rejectsResultsWithoutCoordinatesOrAnyAddressLabel() throws Exception {
        var missingCoordinates = JsonMapper.builder().build().readTree("""
                {"properties":{"formatted":"Bengaluru, India"}}
                """);
        var missingAddress = JsonMapper.builder().build().readTree("""
                {"properties":{"lat":12.9716,"lon":77.5946}}
                """);

        assertThrows(AddressGeocodingService.GeocodingUnavailableException.class,
                () -> geocodingService.mapFeature(missingCoordinates));
        assertThrows(AddressGeocodingService.GeocodingUnavailableException.class,
                () -> geocodingService.mapFeature(missingAddress));
    }
}
