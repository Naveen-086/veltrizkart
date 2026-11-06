package com.veltrizkart.notification.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

class OrderConfirmationEmailListenerTest {
    @Test
    void sendsPaymentAndOrderDetailsToCustomer() {
        JavaMailSender mailSender = org.mockito.Mockito.mock(JavaMailSender.class);
        var listener = new OrderConfirmationEmailListener(mailSender, "orders@veltrizkart.example");
        var event = new OrderPaymentConfirmed(
                42L,
                "customer@example.com",
                "A Customer",
                new BigDecimal("1250.50"),
                "10 Main Road, Chennai, Tamil Nadu, 600001, India");

        listener.sendOrderConfirmation(event);

        var messageCaptor = org.mockito.ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(messageCaptor.capture());
        SimpleMailMessage message = messageCaptor.getValue();
        assertEquals("orders@veltrizkart.example", message.getFrom());
        assertEquals("customer@example.com", message.getTo()[0]);
        assertEquals("Payment confirmed - VeltrizKart order #42", message.getSubject());
        org.junit.jupiter.api.Assertions.assertTrue(message.getText().contains("Amount paid: INR 1250.50"));
        org.junit.jupiter.api.Assertions.assertTrue(message.getText().contains("Order: #42"));
    }

    @Test
    void skipsEmailWhenSenderAddressIsNotConfigured() {
        JavaMailSender mailSender = org.mockito.Mockito.mock(JavaMailSender.class);
        var listener = new OrderConfirmationEmailListener(mailSender, "");
        var event = new OrderPaymentConfirmed(
                42L, "customer@example.com", "A Customer", BigDecimal.TEN, "Chennai");

        listener.sendOrderConfirmation(event);

        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }
}
