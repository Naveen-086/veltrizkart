package com.veltrizkart.payment.service;

import java.nio.charset.StandardCharsets;
import java.math.BigDecimal;
import java.net.URI;
import java.time.Duration;
import java.util.Locale;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.time.OffsetDateTime;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.util.StringUtils;
import org.springframework.http.client.SimpleClientHttpRequestFactory;

import com.veltrizkart.order.entity.Order;
import com.veltrizkart.order.repository.OrderRepository;
import com.veltrizkart.payment.dto.PaymentResponse;
import com.veltrizkart.payment.dto.PaymentVerificationRequest;
import com.veltrizkart.payment.entity.Payment;
import com.veltrizkart.payment.exception.PaymentGatewayException;
import com.veltrizkart.payment.repository.PaymentRepository;
import com.veltrizkart.user.entity.User;
import com.veltrizkart.user.repository.UserRepository;
import com.veltrizkart.notification.service.NotificationService;
import com.veltrizkart.notification.service.OrderPaymentConfirmed;

@Service
@Transactional
public class PaymentService {
    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final String cashfreeAppId;
    private final String cashfreeSecretKey;
    private final String cashfreeApiUrl;
    private final String frontendUrl;
    private final String cashfreeMode;
    private final RestClient cashfreeClient;
    private final NotificationService notificationService;
    private final ApplicationEventPublisher eventPublisher;

    public PaymentService(UserRepository userRepository, OrderRepository orderRepository,
            PaymentRepository paymentRepository,
            @Value("${cashfree.app-id:}") String cashfreeAppId,
            @Value("${cashfree.secret-key:}") String cashfreeSecretKey,
            @Value("${cashfree.api-url:}") String cashfreeApiUrl,
            @Value("${app.frontend.url:http://localhost:3000}") String frontendUrl,
            @Value("${cashfree.environment:sandbox}") String cashfreeMode,
            NotificationService notificationService,
            ApplicationEventPublisher eventPublisher) {
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
        this.paymentRepository = paymentRepository;
        this.cashfreeAppId = cashfreeAppId;
        this.cashfreeSecretKey = cashfreeSecretKey;
        this.cashfreeMode = cashfreeMode == null ? "" : cashfreeMode.trim().toLowerCase(Locale.ROOT);
        if ("production".equals(this.cashfreeMode)
                && (cashfreeAppId == null || cashfreeAppId.isBlank()
                        || cashfreeSecretKey == null || cashfreeSecretKey.isBlank())) {
            throw new IllegalStateException("Cashfree production app ID and secret key must be configured");
        }
        this.cashfreeApiUrl = resolveCashfreeApiUrl(cashfreeApiUrl, this.cashfreeMode);
        this.frontendUrl = frontendUrl.replaceAll("/+$", "");
        this.notificationService = notificationService;
        this.eventPublisher = eventPublisher;
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(20));
        this.cashfreeClient = RestClient.builder()
                .baseUrl(this.cashfreeApiUrl)
                .requestFactory(requestFactory)
                .build();
    }

    private static String resolveCashfreeApiUrl(String configuredApiUrl, String environment) {
        if (!"sandbox".equals(environment) && !"production".equals(environment)) {
            throw new IllegalArgumentException("Cashfree environment must be configured as sandbox or production");
        }
        String expectedHost = "production".equals(environment)
                ? "api.cashfree.com"
                : "sandbox.cashfree.com";
        String apiUrl = configuredApiUrl == null || configuredApiUrl.isBlank()
                ? "https://" + expectedHost
                : configuredApiUrl.trim().replaceAll("/+$", "");
        URI uri = URI.create(apiUrl);
        if (!"https".equalsIgnoreCase(uri.getScheme())
                || !expectedHost.equalsIgnoreCase(uri.getHost())
                || (uri.getPort() != -1 && uri.getPort() != 443)
                || uri.getUserInfo() != null
                || (uri.getRawPath() != null && !uri.getRawPath().isEmpty() && !"/".equals(uri.getRawPath()))
                || uri.getRawQuery() != null
                || uri.getRawFragment() != null) {
            throw new IllegalArgumentException(
                    "Cashfree API URL must use https://" + expectedHost + " for the configured environment");
        }
        return apiUrl;
    }

    public PaymentResponse verify(String email, Long orderId, String providerOrderId) {
        User user = userRepository.findByEmail(email).orElseThrow(() -> new IllegalArgumentException("User not found"));
        Payment payment = paymentRepository.findByOrderUserIdAndOrderId(user.getId(), orderId)
                .orElseThrow(() -> new IllegalArgumentException("Payment not found"));
        if (payment.getStatus() == Payment.PaymentStatus.SUCCESS) {
            return toResponse(payment);
        }
        if (payment.getStatus() != Payment.PaymentStatus.PENDING) {
            throw new IllegalStateException("Payment is already finalized");
        }
        if (!providerOrderId.equals(payment.getProviderOrderId())) {
            throw new IllegalArgumentException("Provider order ID does not match");
        }

        Map<String, Object> cashfreeOrder = getCashfreeOrder(providerOrderId);
        String orderStatus = stringValue(cashfreeOrder.get("order_status"));
        BigDecimal paidAmount = new BigDecimal(String.valueOf(cashfreeOrder.get("order_amount")));
        String currency = stringValue(cashfreeOrder.get("order_currency"));
        if (!"PAID".equals(orderStatus)) {
            throw new IllegalStateException("Cashfree has not confirmed payment for this order yet");
        }
        if (paidAmount.compareTo(payment.getAmount()) != 0 || !"INR".equals(currency)) {
            throw new PaymentGatewayException("Cashfree order amount or currency does not match the marketplace order");
        }
        List<Map<String, Object>> cashfreePayments = getCashfreePayments(providerOrderId);
        String paymentId = cashfreePayments.stream()
                .filter(cashfreePayment -> "SUCCESS".equals(stringValue(cashfreePayment.get("payment_status"))))
                .map(cashfreePayment -> stringValue(cashfreePayment.get("cf_payment_id")))
                .filter(id -> !id.isBlank())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Cashfree has not confirmed a successful payment"));

        payment.setProviderPaymentId(paymentId);
        payment.setStatus(Payment.PaymentStatus.SUCCESS);
        payment.setVerifiedAt(OffsetDateTime.now());
        if (payment.getOrder().getStatus() == Order.OrderStatus.CANCELLED) {
            if (payment.getRefundStatus() == Payment.RefundStatus.NONE) {
                payment.setRefundStatus(Payment.RefundStatus.REQUESTED);
                payment.setRefundAmount(payment.getAmount());
                payment.setRefundRequestedAt(OffsetDateTime.now());
            }
        } else if (payment.getOrder().getStatus() == Order.OrderStatus.PLACED) {
            payment.getOrder().setStatus(Order.OrderStatus.CONFIRMED);
            orderRepository.save(payment.getOrder());
        }
        Payment saved = paymentRepository.save(payment);
        notificationService.paymentChanged(saved);
        if (saved.getRefundStatus() == Payment.RefundStatus.NONE
                && saved.getOrder().getStatus() == Order.OrderStatus.CONFIRMED) {
            var order = saved.getOrder();
            var customer = order.getUser();
            var address = order.getShippingAddress();
            String shippingAddress = Stream.of(
                    address.getAddressLine1(),
                    address.getAddressLine2(),
                    address.getCity(),
                    address.getState(),
                    address.getPostalCode(),
                    address.getCountry())
                    .filter(StringUtils::hasText)
                    .collect(Collectors.joining(", "));
            String customerName = (customer.getFirstName() + " "
                    + (customer.getLastName() == null ? "" : customer.getLastName())).trim();
            eventPublisher.publishEvent(new OrderPaymentConfirmed(
                    order.getId(), customer.getEmail(), customerName, saved.getAmount(), shippingAddress));
        }
        if (saved.getRefundStatus() != Payment.RefundStatus.NONE) {
            notificationService.refundChanged(saved);
        }
        return toResponse(saved);
    }

    public PaymentResponse createPending(String email, Long orderId) {
        return createPending(email, orderId, false);
    }

    public PaymentResponse retryPending(String email, Long orderId) {
        return createPending(email, orderId, true);
    }

    private PaymentResponse createPending(String email, Long orderId, boolean createNewSession) {
        User user = userRepository.findByEmail(email).orElseThrow(() -> new IllegalArgumentException("User not found"));
        Order order = orderRepository.findByIdAndUserId(orderId, user.getId()).orElseThrow(() -> new IllegalArgumentException("Order not found"));
        if (order.getStatus() != Order.OrderStatus.PLACED) {
            throw new IllegalStateException("Only unpaid orders can be paid again");
        }
        Payment payment = paymentRepository.findByOrderId(orderId).orElseGet(() -> {
            Payment created = new Payment(); created.setOrder(order); created.setAmount(order.getTotalAmount()); return created;
        });
        if (payment.getStatus() != Payment.PaymentStatus.PENDING) throw new IllegalStateException("Payment is already finalized");
        if (!"CASHFREE".equals(payment.getProvider())) {
            payment.setProvider("CASHFREE");
            payment.setProviderOrderId(null);
            payment.setProviderSessionId(null);
        }
        if (createNewSession) {
            payment.setProviderOrderId(null);
            payment.setProviderSessionId(null);
        }
        if (payment.getProviderOrderId() == null || payment.getProviderSessionId() == null) {
            CashfreeOrder cashfreeOrder = createCashfreeOrder(order);
            payment.setProviderOrderId(cashfreeOrder.orderId());
            payment.setProviderSessionId(cashfreeOrder.paymentSessionId());
        }
        return toResponse(paymentRepository.save(payment));
    }

    private CashfreeOrder createCashfreeOrder(Order order) {
        if (cashfreeAppId == null || cashfreeAppId.isBlank()
                || cashfreeSecretKey == null || cashfreeSecretKey.isBlank()) {
            throw new PaymentGatewayException("Cashfree app ID and secret key are not configured");
        }
        if (!"sandbox".equals(cashfreeMode) && !"production".equals(cashfreeMode)) {
            throw new PaymentGatewayException("Cashfree environment must be configured as sandbox or production");
        }
        String phone = order.getShippingAddress().getPhone().replaceAll("\\D", "");
        if (phone.length() < 10 || phone.length() > 12) {
            throw new PaymentGatewayException("The delivery address must have a valid 10 to 12 digit phone number for Cashfree");
        }
        try {
            String providerOrderId = "vk_" + order.getId() + "_" + UUID.randomUUID().toString().replace("-", "");
            String returnUrl = frontendUrl + "/orders/" + order.getId()
                    + "?cashfree_order_id={order_id}&marketplace_order_id=" + order.getId();
            Map<String, Object> response = cashfreeClient
                    .post()
                    .uri("/pg/orders")
                    .headers(headers -> {
                        headers.set("x-client-id", cashfreeAppId);
                        headers.set("x-client-secret", cashfreeSecretKey);
                        headers.set("x-api-version", "2023-08-01");
                        headers.set("x-idempotency-key", UUID.randomUUID().toString());
                    })
                    .body(Map.of(
                            "order_id", providerOrderId,
                            "order_amount", order.getTotalAmount(),
                            "order_currency", "INR",
                            "customer_details", Map.of(
                                    "customer_id", "vk_" + order.getUser().getId(),
                                    "customer_name", order.getShippingAddress().getFullName(),
                                    "customer_email", order.getUser().getEmail(),
                                    "customer_phone", phone
                            ),
                            "order_meta", Map.of(
                                    "return_url", returnUrl,
                                    "payment_methods", "upi,cc,dc,nb"
                            )
                    ))
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() { });
            String returnedOrderId = response == null ? null : stringValue(response.get("order_id"));
            String paymentSessionId = response == null ? null : stringValue(response.get("payment_session_id"));
            if (!providerOrderId.equals(returnedOrderId) || paymentSessionId.isBlank()) {
                throw new PaymentGatewayException("Cashfree returned an incomplete payment order");
            }
            return new CashfreeOrder(returnedOrderId, paymentSessionId);
        } catch (RestClientResponseException exception) {
            throw new PaymentGatewayException(
                    "Cashfree rejected payment order creation (HTTP "
                            + exception.getStatusCode().value()
                            + "). Check the Cashfree app ID, secret key, and environment.",
                    exception);
        } catch (ResourceAccessException exception) {
            throw new PaymentGatewayException(
                    "Cashfree order creation timed out or could not connect. Check the network and retry.",
                    exception);
        } catch (RestClientException exception) {
            throw new PaymentGatewayException("Could not connect to Cashfree to create the payment order", exception);
        }
    }

    private Map<String, Object> getCashfreeOrder(String providerOrderId) {
        return cashfreeGet("/pg/orders/{orderId}", providerOrderId,
                new ParameterizedTypeReference<>() { });
    }

    private List<Map<String, Object>> getCashfreePayments(String providerOrderId) {
        return cashfreeGet("/pg/orders/{orderId}/payments", providerOrderId,
                new ParameterizedTypeReference<>() { });
    }

    private <T> T cashfreeGet(String path, String providerOrderId, ParameterizedTypeReference<T> responseType) {
        if (cashfreeAppId == null || cashfreeAppId.isBlank()
                || cashfreeSecretKey == null || cashfreeSecretKey.isBlank()) {
            throw new PaymentGatewayException("Cashfree app ID and secret key are not configured");
        }
        try {
            return cashfreeClient
                    .get()
                    .uri(path, providerOrderId)
                    .headers(headers -> {
                        headers.set("x-client-id", cashfreeAppId);
                        headers.set("x-client-secret", cashfreeSecretKey);
                        headers.set("x-api-version", "2023-08-01");
                    })
                    .retrieve()
                    .body(responseType);
        } catch (RestClientResponseException exception) {
            throw new PaymentGatewayException(
                    "Cashfree could not verify the payment (HTTP " + exception.getStatusCode().value() + ")",
                    exception);
        } catch (ResourceAccessException exception) {
            throw new PaymentGatewayException(
                    "Cashfree payment verification timed out or could not connect. Retry verification.",
                    exception);
        } catch (RestClientException exception) {
            throw new PaymentGatewayException("Could not connect to Cashfree to verify the payment", exception);
        }
    }

    private static String stringValue(Object value) {
        return value == null ? "" : value.toString();
    }

    private record CashfreeOrder(String orderId, String paymentSessionId) { }

    private PaymentResponse toResponse(Payment payment) {
        return new PaymentResponse(payment.getId(), payment.getOrder().getId(), payment.getProvider(),
                payment.getProviderOrderId(), payment.getProviderSessionId(), payment.getStatus(),
                payment.getAmount(), "INR", cashfreeMode);
    }
}
