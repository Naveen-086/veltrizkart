package com.veltrizkart.notification.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.veltrizkart.notification.dto.SellerNotificationResponse;
import com.veltrizkart.notification.service.SellerNotificationService;

@RestController
@RequestMapping("/api/seller/notifications")
public class SellerNotificationController {
    private final SellerNotificationService notificationService;

    public SellerNotificationController(SellerNotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ResponseEntity<List<SellerNotificationResponse>> getMine(Authentication authentication) {
        return ResponseEntity.ok(notificationService.getMine(authentication.getName()));
    }

    @PutMapping("/{notificationId}/read")
    public ResponseEntity<SellerNotificationResponse> markRead(
            Authentication authentication, @PathVariable Long notificationId) {
        return ResponseEntity.ok(notificationService.markRead(authentication.getName(), notificationId));
    }
}
