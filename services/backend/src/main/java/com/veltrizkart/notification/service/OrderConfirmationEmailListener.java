package com.veltrizkart.notification.service;

import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class OrderConfirmationEmailListener {
    private static final Logger logger = LoggerFactory.getLogger(OrderConfirmationEmailListener.class);

    private final JavaMailSender mailSender;
    private final String mailFrom;

    public OrderConfirmationEmailListener(
            JavaMailSender mailSender,
            @Value("${app.mail.from:}") String mailFrom) {
        this.mailSender = mailSender;
        this.mailFrom = mailFrom;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void sendOrderConfirmation(OrderPaymentConfirmed event) {
        if (mailFrom.isBlank()) {
            logger.warn("Order confirmation email not sent for order {}: SMTP_FROM is not configured.",
                    event.orderId());
            return;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(mailFrom);
            message.setTo(event.customerEmail());
            message.setSubject("Payment confirmed - VeltrizKart order #" + event.orderId());
            message.setText("Hello " + event.customerName() + ",\n\n"
                    + "Your payment was successful for the following order.\n\n"
                    + "Order: #" + event.orderId() + "\n"
                    + "Amount paid: INR " + event.amount().setScale(2).toPlainString() + "\n"
                    + "Delivery address: " + event.shippingAddress() + "\n\n"
                    + "You can track your order in your VeltrizKart account.");
            mailSender.send(message);
        } catch (MailException exception) {
            logger.warn("Order confirmation email failed for order {} and customer {}",
                    event.orderId(), event.customerEmail(), exception);
        }
    }
}
