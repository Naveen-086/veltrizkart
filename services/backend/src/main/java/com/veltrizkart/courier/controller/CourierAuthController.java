package com.veltrizkart.courier.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.veltrizkart.auth.dto.LoginRequest;
import com.veltrizkart.auth.service.AuthService;
import com.veltrizkart.courier.dto.CourierActivationRequest;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/courier/auth")
public class CourierAuthController {
    private final AuthService authService;

    public CourierAuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(Map.of(
                "message", "Courier sign in successful",
                "token", authService.loginCourier(request)));
    }

    @PostMapping("/activation/resend")
    public ResponseEntity<Map<String, String>> resendActivation(
            @Valid @RequestBody CourierActivationRequest request) {
        authService.resendCourierActivation(request.email());
        return ResponseEntity.ok(Map.of(
                "message", "If this email belongs to an unverified courier account, an activation link will be sent."));
    }

    @org.springframework.web.bind.annotation.ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<Map<String, String>> handleBadCredentials(BadCredentialsException exception) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("error", "Unauthorized", "message", exception.getMessage()));
    }

    @org.springframework.web.bind.annotation.ExceptionHandler(AuthService.EmailVerificationRequiredException.class)
    public ResponseEntity<Map<String, String>> handleEmailVerificationRequired(
            AuthService.EmailVerificationRequiredException exception) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("error", "Account not activated", "message", exception.getMessage()));
    }

    @org.springframework.web.bind.annotation.ExceptionHandler(MailException.class)
    public ResponseEntity<Map<String, String>> handleMailFailure(MailException exception) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of("error", "Email delivery failed",
                        "message", "We could not send the activation email right now. Please try again later."));
    }

    @org.springframework.web.bind.annotation.ExceptionHandler(AuthService.EmailConfigurationException.class)
    public ResponseEntity<Map<String, String>> handleEmailConfigurationFailure(
            AuthService.EmailConfigurationException exception) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of("error", "Email is not configured",
                        "message", "Account activation email is not configured. Please contact support."));
    }
}
