package com.veltrizkart.notification.service;

import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import com.veltrizkart.notification.entity.SellerNotification;
import com.veltrizkart.notification.entity.SellerNotification.EmailStatus;
import com.veltrizkart.notification.repository.SellerNotificationRepository;

@Service
public class SellerNotificationEmailStatusService {
    private final SellerNotificationRepository notificationRepository;

    public SellerNotificationEmailStatusService(SellerNotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void update(Long notificationId, EmailStatus status, String error) {
        Optional<SellerNotification> result = notificationRepository.findById(notificationId);
        if (result.isEmpty()) {
            throw new IllegalStateException("Seller notification not found: " + notificationId);
        }
        SellerNotification notification = result.get();
        notification.setEmailStatus(status);
        notification.setEmailError(error);
    }
}
