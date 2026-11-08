package com.veltrizkart.auth.controller;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mail.MailException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.veltrizkart.auth.dto.LoginRequest;
import com.veltrizkart.auth.dto.RegisterRequest;
import com.veltrizkart.auth.service.AuthService;
import com.veltrizkart.user.entity.User;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final com.veltrizkart.user.repository.UserRepository userRepository;

    public AuthController(AuthService authService, com.veltrizkart.user.repository.UserRepository userRepository) {
        this.authService = authService;
        this.userRepository = userRepository;
    }

    @org.springframework.web.bind.annotation.GetMapping("/me")
    public ResponseEntity<?> getCurrentUser(org.springframework.security.core.Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        return ResponseEntity.ok(Map.of(
                "id", user.getId(),
                "name", user.getFirstName() + " " + user.getLastName(),
                "email", user.getEmail(),
                "role", resolveHighestRole(user.getRoles()),
                "phone", user.getPhone() != null ? user.getPhone() : ""
        ));
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(
            @Valid @RequestBody RegisterRequest request) {

        User user = authService.register(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(Map.of(
                        "message", "Registration successful",
                        "userId", user.getId(),
                        "email", user.getEmail()
                ));
    }

    @org.springframework.web.bind.annotation.PostMapping("/activate")
    public ResponseEntity<Map<String, String>> activateAccount(
            @org.springframework.web.bind.annotation.RequestParam String token) {
        authService.activateAccount(token);
        return ResponseEntity.ok(Map.of(
                "message", "Your account has been activated. A confirmation email has been sent."));
    }

    @PostMapping("/login")
public ResponseEntity<?> login(
        @Valid @RequestBody LoginRequest request) {

    String token = authService.login(request);

    return ResponseEntity.ok(
            Map.of(
                    "message", "Login successful",
                    "token", token
            )
    );
}

    @org.springframework.web.bind.annotation.ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<Map<String, String>> handleBadCredentials(BadCredentialsException exception) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("error", "Unauthorized", "message", exception.getMessage()));
    }

        @org.springframework.web.bind.annotation.ExceptionHandler(AuthService.EmailAlreadyRegisteredException.class)
        public ResponseEntity<Map<String, String>> handleEmailAlreadyRegistered(
                        AuthService.EmailAlreadyRegisteredException exception) {
                return ResponseEntity.status(HttpStatus.CONFLICT)
                                .body(Map.of("error", "Conflict", "message", exception.getMessage()));
        }

    @org.springframework.web.bind.annotation.ExceptionHandler(AuthService.EmailVerificationRequiredException.class)
    public ResponseEntity<Map<String, String>> handleEmailVerificationRequired(
            AuthService.EmailVerificationRequiredException exception) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("error", "Account not activated", "message", exception.getMessage()));
    }

    @org.springframework.web.bind.annotation.ExceptionHandler(AuthService.InvalidActivationTokenException.class)
    public ResponseEntity<Map<String, String>> handleInvalidActivationToken(
            AuthService.InvalidActivationTokenException exception) {
        return ResponseEntity.badRequest()
                .body(Map.of("error", "Invalid activation link", "message", exception.getMessage()));
    }

    @org.springframework.web.bind.annotation.ExceptionHandler(MailException.class)
    public ResponseEntity<Map<String, String>> handleMailFailure(MailException exception) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of("error", "Email delivery failed",
                        "message", "We could not send the email right now. Please try again later."));
    }

    @org.springframework.web.bind.annotation.ExceptionHandler(AuthService.EmailConfigurationException.class)
    public ResponseEntity<Map<String, String>> handleEmailConfigurationFailure(
            AuthService.EmailConfigurationException exception) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of("error", "Email is not configured",
                        "message", "Account activation email is not configured. Please contact support."));
    }

    @org.springframework.web.bind.annotation.ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidationError(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .filter(value -> value != null && !value.isBlank())
                .distinct()
                .collect(Collectors.joining(". "));
        if (message.isBlank()) {
            message = "Please check the submitted information.";
        }
        return ResponseEntity.badRequest().body(Map.of("error", "Invalid request", "message", message));
    }

    private String resolveHighestRole(Set<com.veltrizkart.user.entity.Role> roles) {
        List<String> priority = List.of("SUPER_ADMIN", "ADMIN", "SELLER", "COURIER_PARTNER", "COURIER_APPLICANT", "CUSTOMER");
        return priority.stream()
                .filter(p -> roles.stream().anyMatch(r -> r.getName().equals(p)))
                .findFirst()
                .orElse("CUSTOMER");
    }
}
