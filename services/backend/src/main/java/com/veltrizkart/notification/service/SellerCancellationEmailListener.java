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

import com.veltrizkart.notification.entity.SellerNotification;
import com.veltrizkart.notification.entity.SellerNotification.EmailStatus;
import com.veltrizkart.notification.repository.SellerNotificationRepository;
import com.veltrizkart.notification.service.SellerNotificationService.SellerCancellationNotificationsCreated;

@Component
public class SellerCancellationEmailListener {
    private static final Logger logger = LoggerFactory.getLogger(SellerCancellationEmailListener.class);

    private final SellerNotificationRepository notificationRepository;
    private final SellerNotificationEmailStatusService emailStatusService;
    private final JavaMailSender mailSender;
    private final String mailHost;
    private final String mailFrom;

    public SellerCancellationEmailListener(
            SellerNotificationRepository notificationRepository,
            SellerNotificationEmailStatusService emailStatusService,
            JavaMailSender mailSender,
            @Value("${spring.mail.host:}") String mailHost,
            @Value("${app.mail.from:}") String mailFrom) {
        this.notificationRepository = notificationRepository;
        this.emailStatusService = emailStatusService;
        this.mailSender = mailSender;
        this.mailHost = mailHost;
        this.mailFrom = mailFrom;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void sendCancellationEmails(SellerCancellationNotificationsCreated event) {
        for (Long notificationId : event.notificationIds()) {
            SellerNotification notification = notificationRepository.findByIdWithSeller(notificationId)
                    .orElseThrow(() -> new IllegalStateException("Seller notification not found: " + notificationId));
            if (mailHost.isBlank() || mailFrom.isBlank()) {
                emailStatusService.update(notificationId, EmailStatus.NOT_CONFIGURED,
                        "Configure SMTP_HOST and SMTP_FROM to email sellers.");
                continue;
            }

            try {
                SimpleMailMessage message = new SimpleMailMessage();
                message.setFrom(mailFrom);
                message.setTo(notification.getSeller().getBusinessEmail());
                message.setSubject(notification.getTitle() + " - VeltrizKart");
                message.setText(notification.getMessage() + "\n\nPlease review the order in your seller dashboard.");
                mailSender.send(message);
                emailStatusService.update(notificationId, EmailStatus.SENT, null);
            } catch (MailException exception) {
                logger.warn("Could not email seller about cancellation notification {}", notificationId, exception);
                emailStatusService.update(notificationId, EmailStatus.FAILED,
                        "Email delivery failed. Check SMTP settings and server availability.");
            }
        }
    }
}
