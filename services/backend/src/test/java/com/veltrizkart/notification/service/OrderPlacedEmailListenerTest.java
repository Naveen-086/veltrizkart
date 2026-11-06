package com.veltrizkart.notification.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

class OrderPlacedEmailListenerTest {

    @Test
    void sendsOrderConfirmationWithTrackingLink() {
        JavaMailSender mailSender = org.mockito.Mockito.mock(JavaMailSender.class);
        var listener = new OrderPlacedEmailListener(mailSender, "orders@veltrizkart.example");
        var event = new OrderPlaced(
                42L,
                "customer@example.com",
                "A Customer",
                new BigDecimal("1250.50"),
                "10 Main Road, Chennai, Tamil Nadu, 600001, India",
                "https://shop.example/orders/42");

        listener.sendOrderPlacedEmail(event);

        var messageCaptor = org.mockito.ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(messageCaptor.capture());
        SimpleMailMessage message = messageCaptor.getValue();
        assertEquals("orders@veltrizkart.example", message.getFrom());
        assertEquals("customer@example.com", message.getTo()[0]);
        assertEquals("Order placed successfully - VeltrizKart #42", message.getSubject());
        assertTrue(message.getText().contains("Order total: INR 1250.50"));
        assertTrue(message.getText().contains("Payment status: Pending"));
        assertTrue(message.getText().contains("https://shop.example/orders/42"));
    }

    @Test
    void skipsEmailWhenSenderAddressIsNotConfigured() {
        JavaMailSender mailSender = org.mockito.Mockito.mock(JavaMailSender.class);
        var listener = new OrderPlacedEmailListener(mailSender, " ");
        var event = new OrderPlaced(
                42L,
                "customer@example.com",
                "A Customer",
                BigDecimal.TEN,
                "Chennai",
                "https://shop.example/orders/42");

        listener.sendOrderPlacedEmail(event);

        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }
}
