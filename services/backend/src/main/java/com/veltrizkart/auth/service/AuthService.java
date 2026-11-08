package com.veltrizkart.auth.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.Base64;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.veltrizkart.auth.dto.LoginRequest;
import com.veltrizkart.auth.dto.RegisterRequest;
import com.veltrizkart.security.JwtService;
import com.veltrizkart.user.entity.Role;
import com.veltrizkart.user.entity.User;
import com.veltrizkart.user.repository.RoleRepository;
import com.veltrizkart.user.repository.UserRepository;

@Service
public class AuthService {
    private static final Logger logger = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final JavaMailSender mailSender;
    private final String frontendUrl;
    private final String mailFrom;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthService(
        UserRepository userRepository,
        RoleRepository roleRepository,
        PasswordEncoder passwordEncoder,
        AuthenticationManager authenticationManager,
        JwtService jwtService,
        JavaMailSender mailSender,
        @Value("${app.frontend.url:http://localhost:3000}") String frontendUrl,
        @Value("${app.mail.from:}") String mailFrom) {

        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.mailSender = mailSender;
        this.frontendUrl = frontendUrl;
        this.mailFrom = mailFrom;
    }

    @Transactional
    public User register(RegisterRequest request) {

        String email = request.getEmail().trim().toLowerCase();

        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyRegisteredException("Email is already registered");
        }

        Role customerRole = roleRepository.findByName("CUSTOMER")
                .orElseThrow(() ->
                        new IllegalStateException("CUSTOMER role not found"));

        User user = new User();

        user.setEmail(email);
        user.setPasswordHash(
                passwordEncoder.encode(request.getPassword())
        );
        user.setFirstName(request.getFirstName().trim());
        user.setLastName(
                request.getLastName() != null
                        ? request.getLastName().trim()
                        : null
        );
        user.setPhone(
                request.getPhone() != null
                        ? request.getPhone().trim()
                        : null
        );
        user.setEnabled(true);
        user.setEmailVerified(false);

        user.getRoles().add(customerRole);

        return userRepository.save(user);
    }


    public String login(LoginRequest request) {
        return login(request, false);
    }

    public String loginCourier(LoginRequest request) {
        return login(request, true);
    }

    public void resendCourierActivation(String email) {
        String normalizedEmail = email.trim().toLowerCase();
        userRepository.findByEmail(normalizedEmail)
                .filter(user -> user.isEnabled() && !user.isEmailVerified())
                .filter(user -> user.getRoles().stream().anyMatch(role ->
                        "COURIER_APPLICANT".equals(role.getName())
                                || "COURIER_PARTNER".equals(role.getName())))
                .ifPresent(user -> {
                    try {
                        sendActivationLink(user);
                    } catch (MailException | EmailConfigurationException exception) {
                        logger.warn("Could not send courier activation email for account {}", normalizedEmail,
                                exception);
                    }
                });
    }

    public void sendCourierActivationLink(User user) {
        sendActivationLink(user);
    }

    private String login(LoginRequest request, boolean courierOnly) {
        String email = request.getEmail().trim().toLowerCase();
        User existingUser = userRepository.findByEmail(email)
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        if (!existingUser.isEnabled()) {
            throw new BadCredentialsException("This account is not active");
        }

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(email, request.getPassword()));

        if (courierOnly && existingUser.getRoles().stream()
                .noneMatch(role -> "COURIER_APPLICANT".equals(role.getName())
                        || "COURIER_PARTNER".equals(role.getName()))) {
            throw new BadCredentialsException("Invalid courier account details");
        }

        boolean requiresEmailVerification = existingUser.getRoles().stream()
                .anyMatch(role -> "CUSTOMER".equals(role.getName())
                        || "COURIER_APPLICANT".equals(role.getName())
                        || "COURIER_PARTNER".equals(role.getName()));
        if (requiresEmailVerification && !existingUser.isEmailVerified()) {
            sendActivationLink(existingUser);
            throw new EmailVerificationRequiredException(
                    "Your account is not activated. An activation link has been sent to your email.");
        }

        return jwtService.generateToken(
                (org.springframework.security.core.userdetails.UserDetails) authentication.getPrincipal());
    }

    @Transactional
    public void activateAccount(String token) {
        if (!StringUtils.hasText(token) || token.length() > 128) {
            throw new InvalidActivationTokenException("This activation link is invalid or has expired.");
        }

        String tokenHash = hashToken(token);
        User user = userRepository.findByEmailVerificationTokenHash(tokenHash)
                .orElseThrow(() -> new InvalidActivationTokenException(
                        "This activation link is invalid or has expired."));

        if (user.getEmailVerificationExpiresAt() == null
                || !user.getEmailVerificationExpiresAt().isAfter(OffsetDateTime.now())) {
            throw new InvalidActivationTokenException("This activation link is invalid or has expired.");
        }

        user.setEmailVerified(true);
        user.setEmailVerificationTokenHash(null);
        user.setEmailVerificationExpiresAt(null);
        userRepository.save(user);
        sendActivationSuccessEmail(user);
    }

    private void sendActivationLink(User user) {
        String from = requireMailFrom();
        String token = generateToken();
        user.setEmailVerificationTokenHash(hashToken(token));
        user.setEmailVerificationExpiresAt(OffsetDateTime.now().plusHours(24));
        userRepository.save(user);

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(user.getEmail());
        message.setSubject("Activate your VeltrizKart account");
        message.setText("Hello " + user.getFirstName() + ",\n\n"
                + "Activate your account using this link (valid for 24 hours):\n"
                + frontendUrl + "/activate?token=" + token
                + "\n\nIf you did not try to sign in, you can ignore this email.");
        mailSender.send(message);
    }

    private void sendActivationSuccessEmail(User user) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(requireMailFrom());
        message.setTo(user.getEmail());
        message.setSubject("Your VeltrizKart account is activated");
        message.setText("Hello " + user.getFirstName() + ",\n\n"
                + "Your VeltrizKart account has been successfully activated. You can now sign in.");
        mailSender.send(message);
    }

    private String requireMailFrom() {
        if (!StringUtils.hasText(mailFrom)) {
            throw new EmailConfigurationException("Email sender is not configured. Set SMTP_FROM.");
        }
        return mailFrom;
    }

    private String generateToken() {
        byte[] tokenBytes = new byte[32];
        secureRandom.nextBytes(tokenBytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(tokenBytes);
    }

    private String hashToken(String token) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }

    public static class EmailVerificationRequiredException extends RuntimeException {
        public EmailVerificationRequiredException(String message) {
            super(message);
        }
    }

    public static class EmailAlreadyRegisteredException extends RuntimeException {
        public EmailAlreadyRegisteredException(String message) {
            super(message);
        }
    }

    public static class InvalidActivationTokenException extends RuntimeException {
        public InvalidActivationTokenException(String message) {
            super(message);
        }
    }

    public static class EmailConfigurationException extends RuntimeException {
        public EmailConfigurationException(String message) {
            super(message);
        }
    }
}