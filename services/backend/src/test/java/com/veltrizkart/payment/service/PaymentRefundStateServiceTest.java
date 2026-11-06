package com.veltrizkart.payment.service;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.lenient;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.veltrizkart.order.entity.Order;
import com.veltrizkart.payment.entity.Payment;
import com.veltrizkart.payment.repository.PaymentRepository;
import com.veltrizkart.notification.service.NotificationService;

@ExtendWith(MockitoExtension.class)
class PaymentRefundStateServiceTest {
    @Mock
    private PaymentRepository paymentRepository;

    private PaymentRefundStateService service;
    private Payment payment;

    @BeforeEach
    void setUp() {
        service = new PaymentRefundStateService(
                paymentRepository, org.mockito.Mockito.mock(NotificationService.class));
        Order order = spy(new Order());
        when(order.getId()).thenReturn(21L);
        order.setStatus(Order.OrderStatus.CANCELLED);

        payment = spy(new Payment());
        lenient().when(payment.getId()).thenReturn(42L);
        payment.setOrder(order);
        payment.setProvider("CASHFREE");
        payment.setProviderOrderId("cashfree_order_21");
        payment.setAmount(new BigDecimal("125.00"));
        payment.setStatus(Payment.PaymentStatus.SUCCESS);
        payment.setRefundStatus(Payment.RefundStatus.REQUESTED);
    }

    @Test
    void preparePersistsAStableRefundRequestBeforeCallingCashfree() {
        when(paymentRepository.findByOrderIdForUpdate(21L)).thenReturn(Optional.of(payment));
        when(paymentRepository.saveAndFlush(payment)).thenReturn(payment);

        PaymentRefundStateService.RefundCommand command = service.prepare(21L);

        assertEquals(PaymentRefundStateService.RefundAction.CREATE, command.action());
        assertEquals(new BigDecimal("125.00"), command.amount());
        assertNotNull(command.refundId());
        org.junit.jupiter.api.Assertions.assertTrue(command.refundId().matches("[A-Za-z0-9]{3,40}"));
        assertNotNull(command.idempotencyKey());
        assertEquals(Payment.RefundStatus.PROCESSING, payment.getRefundStatus());
        verify(paymentRepository).saveAndFlush(payment);
    }

    @Test
    void processingRefundCanOnlyBeReconciledRatherThanCreatedAgain() {
        payment.setRefundStatus(Payment.RefundStatus.PROCESSING);
        payment.setRefundId("vk_refund_42_test");
        payment.setRefundIdempotencyKey("stable-idempotency-key");
        when(paymentRepository.findByOrderIdForUpdate(21L)).thenReturn(Optional.of(payment));

        PaymentRefundStateService.RefundCommand command = service.prepare(21L);

        assertEquals(PaymentRefundStateService.RefundAction.RECONCILE, command.action());
        assertEquals("vk_refund_42_test", command.refundId());
        assertEquals("stable-idempotency-key", command.idempotencyKey());
    }

    @Test
    void onlyProviderSuccessMarksPaymentRefunded() {
        payment.setRefundStatus(Payment.RefundStatus.PROCESSING);
        payment.setRefundId("vk_refund_42_test");
        when(paymentRepository.findByOrderIdForUpdate(21L)).thenReturn(Optional.of(payment));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.updateProviderStatus(
                21L, "vk_refund_42_test", "cf_refund_123", Payment.RefundStatus.SUCCESS, null);

        assertEquals(Payment.RefundStatus.SUCCESS, payment.getRefundStatus());
        assertEquals(Payment.PaymentStatus.REFUNDED, payment.getStatus());
        assertEquals("cf_refund_123", payment.getProviderRefundId());
    }

    @Test
    void uncertainProviderResponseLeavesPaymentPaidAndRefundProcessing() {
        payment.setRefundStatus(Payment.RefundStatus.PROCESSING);
        payment.setRefundId("vk_refund_42_test");
        when(paymentRepository.findByOrderIdForUpdate(21L)).thenReturn(Optional.of(payment));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.recordUnconfirmed(21L, "vk_refund_42_test", "Cashfree timed out.");

        assertEquals(Payment.RefundStatus.PROCESSING, payment.getRefundStatus());
        assertEquals(Payment.PaymentStatus.SUCCESS, payment.getStatus());
        assertEquals("Cashfree timed out.", payment.getRefundFailureReason());
    }
}
