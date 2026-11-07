package com.veltrizkart.seller.service;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import com.veltrizkart.seller.entity.Seller;

@Service
public class CashfreePayoutService {

    private static final Pattern PROVIDER_ERROR_FIELD = Pattern.compile(
            "\"(message|error_description|error_message|sub_code|code)\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\]){1,300})\"",
            Pattern.CASE_INSENSITIVE);

    public record Beneficiary(String id, String method, String maskedDestination) {}
    public record TransferResult(String status, String providerTransferId, String utr, String statusCode) {}

    public static class PayoutRequestException extends RuntimeException {
        private final boolean rejected;

        public PayoutRequestException(String message, boolean rejected, Throwable cause) {
            super(message, cause);
            this.rejected = rejected;
        }

        public boolean isRejected() {
            return rejected;
        }
    }

    private final String clientId;
    private final String clientSecret;
    private final String environment;
    private final RestClient client;

    public CashfreePayoutService(
            @Value("${cashfree.payout.client-id:}") String clientId,
            @Value("${cashfree.payout.client-secret:}") String clientSecret,
            @Value("${cashfree.payout.environment:sandbox}") String environment,
            @Value("${cashfree.payout.api-url:}") String configuredApiUrl) {
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.environment = environment == null ? "" : environment.trim().toLowerCase(Locale.ROOT);
        if ("production".equals(this.environment)
                && (clientId == null || clientId.isBlank() || clientSecret == null || clientSecret.isBlank())) {
            throw new IllegalStateException("Cashfree production Payouts credentials must be configured");
        }
        String baseUrl = resolveApiUrl(configuredApiUrl, this.environment);
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(20));
        this.client = RestClient.builder()
                .baseUrl(baseUrl.replaceAll("/+$", ""))
                .requestFactory(requestFactory)
                .build();
    }

    private static String resolveApiUrl(String configuredApiUrl, String environment) {
        if (!"sandbox".equals(environment) && !"production".equals(environment)) {
            throw new IllegalArgumentException("Cashfree Payouts environment must be sandbox or production");
        }
        String expectedHost = "production".equals(environment)
                ? "api.cashfree.com"
                : "sandbox.cashfree.com";
        String apiUrl = configuredApiUrl == null || configuredApiUrl.isBlank()
                ? "https://" + expectedHost + "/payout"
                : configuredApiUrl.trim().replaceAll("/+$", "");
        URI uri = URI.create(apiUrl);
        if (!"https".equalsIgnoreCase(uri.getScheme())
                || !expectedHost.equalsIgnoreCase(uri.getHost())
                || (uri.getPort() != -1 && uri.getPort() != 443)
                || uri.getUserInfo() != null
                || !"/payout".equals(uri.getRawPath())
                || uri.getRawQuery() != null
                || uri.getRawFragment() != null) {
            throw new IllegalArgumentException(
                    "Cashfree Payouts API URL must use https://" + expectedHost
                            + "/payout for the configured environment");
        }
        return apiUrl;
    }

    public void validateConfiguration() {
        if (clientId == null || clientId.isBlank() || clientSecret == null || clientSecret.isBlank()) {
            throw new IllegalStateException("Cashfree Payouts client ID and secret are not configured");
        }
        if (!"sandbox".equalsIgnoreCase(environment) && !"production".equalsIgnoreCase(environment)) {
            throw new IllegalStateException("Cashfree Payouts environment must be sandbox or production");
        }
    }

    public Beneficiary createBeneficiary(Seller seller, String method, String vpa,
            String accountNumber, String ifsc) {
        return createBeneficiary(seller.getContactPerson(), method, vpa, accountNumber, ifsc);
    }

    public Beneficiary createBeneficiary(String recipientName, String method, String vpa,
            String accountNumber, String ifsc) {
        validateConfiguration();
        String beneficiaryId = "VK_" + UUID.randomUUID().toString().replace("-", "");
        Map<String, Object> instrument = new LinkedHashMap<>();
        String maskedDestination;
        if ("UPI".equals(method)) {
            instrument.put("vpa", vpa);
            int at = vpa.indexOf('@');
            maskedDestination = (at > 1 ? vpa.substring(0, 1) + "***" : "***")
                    + (at >= 0 ? vpa.substring(at) : "");
        } else {
            instrument.put("bank_account_number", accountNumber);
            instrument.put("bank_ifsc", ifsc);
            maskedDestination = "****" + accountNumber.substring(Math.max(0, accountNumber.length() - 4))
                    + " / " + ifsc;
        }

        String beneficiaryName = recipientName.replaceAll("[^A-Za-z ]", " ").trim()
                .replaceAll("\\s+", " ");
        if (beneficiaryName.isBlank()) {
            beneficiaryName = "VeltrizKart Recipient";
        }
        if (beneficiaryName.length() > 100) {
            beneficiaryName = beneficiaryName.substring(0, 100).trim();
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("beneficiary_id", beneficiaryId);
        body.put("beneficiary_name", beneficiaryName);
        body.put("beneficiary_instrument_details", instrument);
        try {
            client.post()
                    .uri("/beneficiary")
                    .headers(this::applyHeaders)
                    .body(body)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException exception) {
            String message = "Cashfree could not register the payout destination (HTTP "
                    + exception.getStatusCode().value() + ")";
            if (exception.getStatusCode().value() == 403) {
                String responseBody = exception.getResponseBodyAsString();
                message = responseBody.toLowerCase().contains("ip not whitelisted")
                        ? "Cashfree blocked this server because its public IP is not allowlisted. "
                                + "Ask the Cashfree account administrator to allowlist the backend server's "
                                + "outbound public IP in Payout settings."
                        : "Cashfree denied payout destination registration (HTTP 403). Check the Payout API "
                                + "permissions and the backend server's IP allowlist in Cashfree.";
            }
            throw new PayoutRequestException(
                    message,
                    exception.getStatusCode().is4xxClientError(), exception);
        } catch (RestClientException exception) {
            throw new PayoutRequestException(
                    "Cashfree could not confirm registration of the payout destination",
                    false, exception);
        }
        return new Beneficiary(beneficiaryId, method, maskedDestination);
    }

    public TransferResult createTransfer(String transferId, String beneficiaryId, String method,
            BigDecimal amount) {
        validateConfiguration();
        Map<String, Object> beneficiary = Map.of("beneficiary_id", beneficiaryId);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("transfer_id", transferId);
        body.put("transfer_amount", amount);
        body.put("transfer_currency", "INR");
        body.put("transfer_mode", "UPI".equals(method) ? "upi" : "banktransfer");
        body.put("beneficiary_details", beneficiary);
        try {
            Map<String, Object> response = client.post()
                    .uri("/transfers")
                    .headers(this::applyHeaders)
                    .body(body)
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() {});
            return result(response);
        } catch (RestClientResponseException exception) {
            int statusCode = exception.getStatusCode().value();
            boolean rejected = exception.getStatusCode().is4xxClientError()
                    && statusCode != 409 && statusCode != 429;
            String message = rejected
                    ? "Cashfree rejected the payout request (HTTP " + statusCode + ")"
                    : "Cashfree could not confirm the payout request; its status must be checked";
            if (statusCode == 403) {
                String responseBody = exception.getResponseBodyAsString();
                String providerDetail = extractProviderError(responseBody);
                String lowerResponse = responseBody.toLowerCase();
                message = (lowerResponse.contains("ip") && (lowerResponse.contains("whitelist")
                        || lowerResponse.contains("allowlist")))
                        ? "Cashfree blocked the payout because the backend server's public IP is not allowlisted. "
                                + "Ask the Cashfree account administrator to allowlist the backend's outbound IP."
                        : "Cashfree denied the payout request (HTTP 403)"
                                + (providerDetail == null ? "." : ": " + providerDetail + ".")
                                + " Verify the payout API credentials and environment match, that payouts are "
                                + "enabled for the Cashfree account, and that the backend server's outbound IP "
                                + "is allowlisted.";
            }
            throw new PayoutRequestException(
                    message, rejected, exception);
        } catch (RestClientException exception) {
            throw new PayoutRequestException(
                    "Cashfree could not confirm the payout request; its status must be checked",
                    false, exception);
        }
    }

    public TransferResult getTransferStatus(String transferId) {
        validateConfiguration();
        try {
            Map<String, Object> response = client.get()
                    .uri(uriBuilder -> uriBuilder.path("/transfers")
                            .queryParam("transfer_id", transferId).build())
                    .headers(this::applyHeaders)
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() {});
            return result(response);
        } catch (RestClientException exception) {
            throw new PayoutRequestException(
                    "Cashfree could not return the payout status. Retry the status check later.",
                    false, exception);
        }
    }

    private void applyHeaders(org.springframework.http.HttpHeaders headers) {
        headers.set("x-client-id", clientId);
        headers.set("x-client-secret", clientSecret);
        headers.set("x-api-version", "2024-01-01");
        headers.set("x-request-id", UUID.randomUUID().toString());
    }

    private TransferResult result(Map<String, Object> response) {
        if (response == null) {
            return new TransferResult("PROCESSING", null, null, null);
        }
        return new TransferResult(
                value(response.get("status")),
                value(response.get("cf_transfer_id")),
                value(response.get("transfer_utr")),
                value(response.get("status_code")));
    }

    private String value(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    static String extractProviderError(String responseBody) {
        if (responseBody == null || responseBody.isBlank()) {
            return null;
        }
        Map<String, String> details = new LinkedHashMap<>();
        Matcher matcher = PROVIDER_ERROR_FIELD.matcher(responseBody);
        while (matcher.find()) {
            details.putIfAbsent(matcher.group(1).toLowerCase(), matcher.group(2));
        }
        for (String field : new String[] { "message", "error_description", "error_message", "sub_code", "code" }) {
            String detail = details.get(field);
            if (detail != null) {
                return detail.replace("\\\"", "\"").replace("\\n", " ").replace("\\r", " ").replace("\\\\", "\\");
            }
        }
        return null;
    }
}
