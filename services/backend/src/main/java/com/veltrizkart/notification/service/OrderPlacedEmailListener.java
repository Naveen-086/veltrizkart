package com.veltrizkart.notification.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import org.springframework.util.StringUtils;

@Component
public class OrderPlacedEmailListener {
    private static final Logger logger = LoggerFactory.getLogger(OrderPlacedEmailListener.class);

    private final JavaMailSender mailSender;
    private final String mailFrom;

    public OrderPlacedEmailListener(
            JavaMailSender mailSender,
            @Value("${app.mail.from:}") String mailFrom) {
        this.mailSender = mailSender;
        this.mailFrom = mailFrom;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void sendOrderPlacedEmail(OrderPlaced event) {
        if (!StringUtils.hasText(mailFrom)) {
            logger.warn("Order confirmation email not sent for order {}: SMTP_FROM is not configured.",
                    event.orderId());
            return;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(mailFrom);
            message.setTo(event.customerEmail());
            message.setSubject("Order placed successfully - VeltrizKart #" + event.orderId());
            message.setText("Hello " + event.customerName() + ",\n\n"
                    + "Your order has been placed successfully.\n\n"
                    + "Order: #" + event.orderId() + "\n"
                    + "Order total: INR " + event.amount().setScale(2).toPlainString() + "\n"
                    + "Payment status: Pending. If you have not completed payment, please finish checkout "
                    + "from your account.\n"
                    + "Delivery address: " + event.shippingAddress() + "\n\n"
                    + "Track your order here:\n" + event.trackingUrl() + "\n");
            mailSender.send(message);
        } catch (MailException exception) {
            logger.warn("Order confirmation email failed for order {} and customer {}",
                    event.orderId(), event.customerEmail(), exception);
        }
    }
}
