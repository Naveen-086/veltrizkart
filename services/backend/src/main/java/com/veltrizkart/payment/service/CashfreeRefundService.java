package com.veltrizkart.payment.service;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import com.veltrizkart.payment.dto.RefundResponse;
import com.veltrizkart.payment.entity.Payment.RefundStatus;
import com.veltrizkart.payment.service.PaymentRefundStateService.RefundAction;
import com.veltrizkart.payment.service.PaymentRefundStateService.RefundCommand;

@Service
public class CashfreeRefundService {
    private static final String API_VERSION = "2023-08-01";

    private final PaymentRefundStateService refundStateService;
    private final String appId;
    private final String secretKey;
    private final RestClient cashfreeClient;

    public CashfreeRefundService(
            PaymentRefundStateService refundStateService,
            @Value("${cashfree.app-id:}") String appId,
            @Value("${cashfree.secret-key:}") String secretKey,
            @Value("${cashfree.api-url:https://sandbox.cashfree.com}") String apiUrl) {
        this.refundStateService = refundStateService;
        this.appId = appId;
        this.secretKey = secretKey;
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(20));
        this.cashfreeClient = RestClient.builder()
                .baseUrl(apiUrl.replaceAll("/+$", ""))
                .requestFactory(requestFactory)
                .build();
    }

    public RefundResponse initiateOrReconcile(Long orderId) {
        RefundCommand command = refundStateService.prepare(orderId);
        if (command.action() == RefundAction.DONE) {
            return refundStateService.getCurrent(orderId);
        }
        if (appId.isBlank() || secretKey.isBlank()) {
            if (command.action() == RefundAction.CREATE) {
                return refundStateService.recordRejected(orderId, command.refundId(),
                        "Cashfree app ID and secret key are not configured.");
            }
            return refundStateService.recordUnconfirmed(orderId, command.refundId(),
                    "Cashfree credentials are not configured, so the refund status could not be checked.");
        }
        try {
            Map<String, Object> response = command.action() == RefundAction.CREATE
                    ? createRefund(command)
                    : getRefund(command);
            if (response == null) {
                return refundStateService.recordUnconfirmed(orderId, command.refundId(),
                        "Cashfree returned an empty refund response. Check the status before retrying.");
            }
            return updateFromCashfree(command, response);
        } catch (RestClientResponseException exception) {
            int statusCode = exception.getStatusCode().value();
            if (command.action() == RefundAction.CREATE && statusCode >= 400 && statusCode < 500) {
                return refundStateService.recordRejected(orderId, command.refundId(),
                        "Cashfree rejected the refund request (HTTP " + statusCode + ").");
            }
            return refundStateService.recordUnconfirmed(orderId, command.refundId(),
                    "Cashfree did not confirm the refund response. Check the status before retrying.");
        } catch (ResourceAccessException exception) {
            return refundStateService.recordUnconfirmed(orderId, command.refundId(),
                    "Cashfree timed out before confirming the refund. Check the status before retrying.");
        } catch (RestClientException exception) {
            return refundStateService.recordUnconfirmed(orderId, command.refundId(),
                    "Cashfree could not confirm the refund response. Check the status before retrying.");
        }
    }

    private Map<String, Object> createRefund(RefundCommand command) {
        return cashfreeClient.post()
                .uri("/pg/orders/{orderId}/refunds", command.providerOrderId())
                .headers(headers -> {
                    headers.set("x-client-id", appId);
                    headers.set("x-client-secret", secretKey);
                    headers.set("x-api-version", API_VERSION);
                    headers.set("x-idempotency-key", command.idempotencyKey());
                })
                .body(Map.of(
                        "refund_id", command.refundId(),
                        "refund_amount", command.amount(),
                        "refund_note", "Customer cancellation for marketplace order #" + command.orderId()))
                .retrieve()
                .body(new ParameterizedTypeReference<>() { });
    }

    private Map<String, Object> getRefund(RefundCommand command) {
        return cashfreeClient.get()
                .uri("/pg/orders/{orderId}/refunds/{refundId}",
                        command.providerOrderId(), command.refundId())
                .headers(headers -> {
                    headers.set("x-client-id", appId);
                    headers.set("x-client-secret", secretKey);
                    headers.set("x-api-version", API_VERSION);
                })
                .retrieve()
                .body(new ParameterizedTypeReference<>() { });
    }

    private RefundResponse updateFromCashfree(RefundCommand command, Map<String, Object> response) {
        String rawStatus = value(response, "refund_status");
        RefundStatus status = mapStatus(rawStatus);
        BigDecimal amount = decimalValue(response.get("refund_amount"));
        if (status == RefundStatus.SUCCESS && (amount == null || amount.compareTo(command.amount()) != 0)) {
            return refundStateService.recordUnconfirmed(command.orderId(), command.refundId(),
                    "Cashfree returned a refund amount that does not match the requested amount.");
        }
        String providerRefundId = value(response, "cf_refund_id");
        if (providerRefundId.isBlank()) {
            providerRefundId = null;
        }
        String reason = status == RefundStatus.PROCESSING
                ? value(response, "status_description")
                : status == RefundStatus.FAILED ? value(response, "status_description") : null;
        if (status == RefundStatus.PROCESSING && (reason == null || reason.isBlank())) {
            reason = rawStatus.isBlank()
                    ? "Cashfree returned an unknown refund status; check again before retrying."
                    : "Cashfree refund status: " + rawStatus + ". Check again before retrying.";
        }
        return refundStateService.updateProviderStatus(
                command.orderId(), command.refundId(), providerRefundId, status, reason);
    }

    private static RefundStatus mapStatus(String status) {
        return switch (status) {
            case "SUCCESS" -> RefundStatus.SUCCESS;
            case "PENDING", "PENDING_APPROVAL", "ONHOLD" -> RefundStatus.PROCESSING;
            case "CANCELLED", "REJECTED" -> RefundStatus.FAILED;
            default -> RefundStatus.PROCESSING;
        };
    }

    private static String value(Map<String, Object> response, String key) {
        Object value = response.get(key);
        return value == null ? "" : value.toString();
    }

    private static BigDecimal decimalValue(Object value) {
        return value == null ? null : new BigDecimal(value.toString());
    }
}
