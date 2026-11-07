package com.veltrizkart.payment.service;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.Mock;
import org.springframework.context.ApplicationEventPublisher;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import com.veltrizkart.order.entity.Order;
import com.veltrizkart.order.repository.OrderRepository;
import com.veltrizkart.payment.entity.Payment;
import com.veltrizkart.payment.exception.PaymentGatewayException;
import com.veltrizkart.payment.repository.PaymentRepository;
import com.veltrizkart.user.entity.User;
import com.veltrizkart.user.repository.UserRepository;
import com.veltrizkart.notification.service.NotificationService;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    private PaymentService service;
    private User user;
    private Payment payment;

    @BeforeEach
    void setUp() {
        service = new PaymentService(userRepository, orderRepository, paymentRepository,
                "test-cashfree-app-id", "test-cashfree-secret", "https://sandbox.cashfree.com",
                "http://localhost:3000", "sandbox", org.mockito.Mockito.mock(NotificationService.class),
                eventPublisher);
        user = spy(new User());
        lenient().when(user.getId()).thenReturn(7L);
        user.setEmail("customer@example.com");

        Order order = spy(new Order());
        lenient().when(order.getId()).thenReturn(21L);
        order.setUser(user);
        order.setTotalAmount(new BigDecimal("100.00"));

        payment = new Payment();
        payment.setOrder(order);
        payment.setAmount(new BigDecimal("100.00"));
        payment.setProviderOrderId("cf_order_test");
        payment.setProviderSessionId("payment_session_test");
        payment.setStatus(Payment.PaymentStatus.PENDING);
    }

    @Test
    void createPendingRejectsMissingCashfreeCredentials() {
        PaymentService unconfiguredService = new PaymentService(
                userRepository, orderRepository, paymentRepository, "", "",
                "https://sandbox.cashfree.com", "http://localhost:3000", "sandbox",
                org.mockito.Mockito.mock(NotificationService.class),
                eventPublisher);
        when(userRepository.findByEmail("customer@example.com")).thenReturn(Optional.of(user));
        when(orderRepository.findByIdAndUserId(21L, 7L)).thenReturn(Optional.of(payment.getOrder()));
        when(paymentRepository.findByOrderId(21L)).thenReturn(Optional.empty());

        assertThrows(PaymentGatewayException.class,
                () -> unconfiguredService.createPending("customer@example.com", 21L));

        verify(paymentRepository, never()).save(any(Payment.class));
    }

    @Test
    void verifyRejectsOrderIdMismatchWithoutCallingGatewayOrSaving() {
        when(userRepository.findByEmail("customer@example.com")).thenReturn(Optional.of(user));
        when(paymentRepository.findByOrderUserIdAndOrderId(7L, 21L)).thenReturn(Optional.of(payment));

        assertThrows(IllegalArgumentException.class,
                () -> service.verify("customer@example.com", 21L, "another_order"));

        verify(paymentRepository, never()).save(any(Payment.class));
    }

    @Test
    void rejectsCashfreeApiHostThatDoesNotMatchEnvironment() {
        assertThrows(IllegalArgumentException.class, () -> new PaymentService(
                userRepository, orderRepository, paymentRepository,
                "test-cashfree-app-id", "test-cashfree-secret", "https://sandbox.cashfree.com",
                "https://shop.example.com", "production",
                org.mockito.Mockito.mock(NotificationService.class), eventPublisher));
    }

    @Test
    void defaultsProductionCashfreeApiToProductionHost() {
        new PaymentService(
                userRepository, orderRepository, paymentRepository,
                "test-cashfree-app-id", "test-cashfree-secret", "",
                "https://shop.example.com", "production",
                org.mockito.Mockito.mock(NotificationService.class), eventPublisher);
    }

    @Test
    void requiresCashfreeCredentialsForProductionMode() {
        assertThrows(IllegalStateException.class, () -> new PaymentService(
                userRepository, orderRepository, paymentRepository,
                "", "", "",
                "https://shop.example.com", "production",
                org.mockito.Mockito.mock(NotificationService.class), eventPublisher));
    }
}
