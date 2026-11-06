package com.veltrizkart.customer.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;

import com.veltrizkart.customer.dto.GeocodedAddressResponse;

import tools.jackson.databind.JsonNode;

@Service
public class AddressGeocodingService {
    private static final String GEOAPIFY_ENDPOINT = "https://api.geoapify.com/v1/geocode";

    private final String apiKey;
    private final RestClient restClient;

    public AddressGeocodingService(@Value("${app.geoapify.api-key:}") String apiKey) {
        this.apiKey = apiKey;
        this.restClient = RestClient.create();
    }

    public GeocodedAddressResponse reverseGeocode(double latitude, double longitude) {
        GeocodedAddressResponse detailedAddress = lookup(reverseGeocodeUri(latitude, longitude, null));
        JsonNode cityFeature = findFeature(reverseGeocodeUri(latitude, longitude, "city"));
        if (cityFeature == null) {
            return detailedAddress;
        }
        return mergeMissingComponents(detailedAddress, mapFeature(cityFeature));
    }

    public GeocodedAddressResponse geocodeAddress(String address) {
        return geocodeAddress(address, "");
    }

    public GeocodedAddressResponse geocodeAddress(String address, String country) {
        if (!StringUtils.hasText(address)) {
            throw new GeocodingUnavailableException("A service address is required to locate this courier partner.");
        }
        var uriBuilder = UriComponentsBuilder.fromUriString(GEOAPIFY_ENDPOINT + "/search")
                .queryParam("text", address)
                .queryParam("limit", 5)
                .queryParam("apiKey", apiKey);
        if ("india".equalsIgnoreCase(country)) {
            uriBuilder.queryParam("filter", "countrycode:in");
        }
        String uri = uriBuilder.build().encode().toUriString();
        GeocodedAddressResponse addressResult = lookup(uri);
        if (StringUtils.hasText(addressResult.city()) && StringUtils.hasText(addressResult.state())) {
            return addressResult;
        }

        JsonNode reverseResult = findFeature(reverseGeocodeUri(
                addressResult.latitude(), addressResult.longitude(), "city"));
        if (reverseResult == null) {
            return addressResult;
        }
        GeocodedAddressResponse reverseAddress = mapFeature(reverseResult);
        return mergeMissingComponents(addressResult, reverseAddress);
    }

    GeocodedAddressResponse mergeMissingComponents(
            GeocodedAddressResponse addressResult,
            GeocodedAddressResponse reverseAddress) {
        return new GeocodedAddressResponse(
                addressResult.addressLine1(),
                    firstText(reverseAddress.city(), addressResult.city()),
                    firstText(reverseAddress.state(), addressResult.state()),
                firstText(addressResult.postalCode(), reverseAddress.postalCode()),
                firstText(addressResult.country(), reverseAddress.country()),
                addressResult.latitude(),
                addressResult.longitude());
    }

    private GeocodedAddressResponse lookup(String uri) {
        JsonNode feature = findFeature(uri);
        if (feature == null) {
            throw new GeocodingUnavailableException(
                    "Geoapify could not find this address. Check the address and try again.");
        }
        return mapFeature(feature);
    }

    private JsonNode findFeature(String uri) {
        if (!StringUtils.hasText(apiKey)) {
            throw new GeocodingNotConfiguredException("Geoapify address lookup is not configured. Set GEOAPIFY_API_KEY.");
        }
        try {
            JsonNode response = restClient.get().uri(uri).retrieve().body(JsonNode.class);
            return selectBestFeature(response == null ? null : response.path("features"));
        } catch (RestClientException exception) {
            throw new GeocodingUnavailableException(
                    "Geoapify address lookup failed. Check your address and API configuration, then try again.",
                    exception);
        }
    }

    JsonNode selectBestFeature(JsonNode features) {
        if (features == null || !features.isArray()) {
            return null;
        }
        JsonNode bestFeature = null;
        double bestConfidence = Double.NEGATIVE_INFINITY;
        int bestScore = -1;
        for (int i = 0; i < features.size(); i++) {
            JsonNode feature = features.get(i);
            JsonNode properties = feature.path("properties");
            if (!Double.isFinite(properties.path("lat").asDouble(Double.NaN))
                    || !Double.isFinite(properties.path("lon").asDouble(Double.NaN))) {
                continue;
            }
            double confidence = properties.path("rank").path("confidence").asDouble(-1);
            int score = addressCompletenessScore(properties);
            if (confidence > bestConfidence || (confidence == bestConfidence && score > bestScore)) {
                bestFeature = feature;
                bestConfidence = confidence;
                bestScore = score;
            }
        }
        return bestFeature;
    }

    private int addressCompletenessScore(JsonNode properties) {
        int score = 0;
        if (StringUtils.hasText(firstText(properties, "address_line1", "name", "formatted"))) score += 1;
        if (StringUtils.hasText(firstText(properties, "city", "town", "village", "municipality", "suburb",
                "district", "county", "state_district"))) score += 4;
        if (StringUtils.hasText(firstText(properties, "state", "state_code", "region"))) score += 4;
        if (StringUtils.hasText(firstText(properties, "postcode"))) score += 2;
        if (StringUtils.hasText(firstText(properties, "country"))) score += 1;
        return score;
    }

    private String reverseGeocodeUri(double latitude, double longitude, String type) {
        var uriBuilder = UriComponentsBuilder.fromUriString(GEOAPIFY_ENDPOINT + "/reverse")
                .queryParam("lat", latitude)
                .queryParam("lon", longitude)
                .queryParam("apiKey", apiKey);
        if (StringUtils.hasText(type)) {
            uriBuilder.queryParam("type", type);
        }
        return uriBuilder.build().encode().toUriString();
    }

    GeocodedAddressResponse mapFeature(JsonNode feature) {
        JsonNode properties = feature.path("properties");
        double latitude = properties.path("lat").asDouble(Double.NaN);
        double longitude = properties.path("lon").asDouble(Double.NaN);
        if (!Double.isFinite(latitude) || !Double.isFinite(longitude)) {
            throw new GeocodingUnavailableException("Geoapify returned invalid location coordinates.");
        }

        String addressLine1 = firstText(properties, "address_line1", "name", "formatted");
        String city = firstText(properties, "city", "town", "village", "municipality", "suburb", "district",
                "county", "state_district");
        String state = firstText(properties, "state", "state_code", "region");
        String postalCode = firstText(properties, "postcode");
        String country = firstText(properties, "country");
        if (!StringUtils.hasText(addressLine1)) {
            throw new GeocodingUnavailableException(
                    "Geoapify found the location but returned no address details. Enter your address manually.");
        }
        return new GeocodedAddressResponse(addressLine1, city, state, postalCode, country, latitude, longitude);
    }

    private String firstText(JsonNode properties, String... names) {
        for (String name : names) {
            String value = properties.path(name).asText("");
            if (StringUtils.hasText(value)) return value;
        }
        return "";
    }

    private String firstText(String... values) {
        for (String value : values) {
            if (StringUtils.hasText(value)) return value;
        }
        return "";
    }

    public static class GeocodingNotConfiguredException extends RuntimeException {
        public GeocodingNotConfiguredException(String message) { super(message); }
    }

    public static class GeocodingUnavailableException extends RuntimeException {
        public GeocodingUnavailableException(String message) { super(message); }
        public GeocodingUnavailableException(String message, Throwable cause) { super(message, cause); }
    }
}
