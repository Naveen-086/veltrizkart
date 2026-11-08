package com.veltrizkart.auth.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.veltrizkart.auth.dto.LoginRequest;
import com.veltrizkart.auth.dto.RegisterRequest;
import com.veltrizkart.security.JwtService;
import com.veltrizkart.user.entity.Role;
import com.veltrizkart.user.entity.User;
import com.veltrizkart.user.repository.RoleRepository;
import com.veltrizkart.user.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtService jwtService;

    @Mock
    private BrevoTransactionalEmailSender activationEmailSender;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, roleRepository, passwordEncoder,
            authenticationManager, jwtService, activationEmailSender,
            "https://shop.example", "no-reply@shop.example");
    }

    @Test
    void duplicateRegistrationDoesNotSaveAnotherUser() {
        RegisterRequest request = new RegisterRequest();
        request.setEmail("existing@example.com");
        when(userRepository.existsByEmail("existing@example.com")).thenReturn(true);

        assertThrows(AuthService.EmailAlreadyRegisteredException.class, () -> authService.register(request));

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void unverifiedCustomerLoginSendsHashedOneTimeActivationLink() {
        User user = customerUser(false);
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(authenticationManager.authenticate(any(Authentication.class))).thenReturn(
                authenticatedUser(user.getEmail()));

        LoginRequest request = new LoginRequest();
        request.setEmail(user.getEmail());
        request.setPassword("correct-password");

        assertThrows(AuthService.EmailVerificationRequiredException.class, () -> authService.login(request));

        ArgumentCaptor<String> messageBody = ArgumentCaptor.forClass(String.class);
        verify(activationEmailSender).send(anyString(), eq(user.getEmail()), eq(user.getFirstName()),
            eq("Activate your VeltrizKart account"), messageBody.capture());
        String text = messageBody.getValue();
        Matcher tokenMatcher = Pattern.compile("/activate\\?token=([^\\s]+)").matcher(text);
        assertTrue(tokenMatcher.find());
        assertEquals(hashToken(tokenMatcher.group(1)), user.getEmailVerificationTokenHash());
        assertTrue(user.getEmailVerificationExpiresAt().isAfter(OffsetDateTime.now()));
    }

    @Test
    void unverifiedCourierApplicantMustActivateEmailBeforeLogin() {
        User user = new User();
        user.setEmail("courier@example.com");
        user.setFirstName("Courier");
        user.setEmailVerified(false);
        Role role = new Role();
        role.setName("COURIER_APPLICANT");
        user.getRoles().add(role);
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(authenticationManager.authenticate(any(Authentication.class))).thenReturn(
                authenticatedUser(user.getEmail()));

        LoginRequest request = new LoginRequest();
        request.setEmail(user.getEmail());
        request.setPassword("correct-password");

        assertThrows(AuthService.EmailVerificationRequiredException.class, () -> authService.login(request));

        ArgumentCaptor<String> messageBody = ArgumentCaptor.forClass(String.class);
        verify(activationEmailSender).send(anyString(), eq(user.getEmail()), eq(user.getFirstName()),
            eq("Activate your VeltrizKart account"), messageBody.capture());
        assertTrue(messageBody.getValue().contains("/activate?token="));
    }

    @Test
    void courierLoginRejectsCustomerAccountsEvenWithValidCredentials() {
        User user = customerUser(true);
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(authenticationManager.authenticate(any(Authentication.class))).thenReturn(
                authenticatedUser(user.getEmail()));

        LoginRequest request = new LoginRequest();
        request.setEmail(user.getEmail());
        request.setPassword("correct-password");

        assertThrows(BadCredentialsException.class, () -> authService.loginCourier(request));
        org.mockito.Mockito.verifyNoInteractions(jwtService);
    }

    @Test
    void courierLoginIssuesTokenForApprovedCourierRole() {
        User user = new User();
        user.setEmail("courier@example.com");
        user.setEmailVerified(true);
        Role role = new Role();
        role.setName("COURIER_PARTNER");
        user.getRoles().add(role);
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));
        when(authenticationManager.authenticate(any(Authentication.class))).thenReturn(
                authenticatedUser(user.getEmail()));
        when(jwtService.generateToken(any(UserDetails.class))).thenReturn("courier-token");

        LoginRequest request = new LoginRequest();
        request.setEmail(user.getEmail());
        request.setPassword("correct-password");

        assertEquals("courier-token", authService.loginCourier(request));
    }

    @Test
    void courierActivationResendSendsLinkOnlyForUnverifiedCourierAccounts() {
        User user = new User();
        user.setEmail("courier@example.com");
        user.setFirstName("Courier");
        user.setEmailVerified(false);
        Role role = new Role();
        role.setName("COURIER_PARTNER");
        user.getRoles().add(role);
        when(userRepository.findByEmail(user.getEmail())).thenReturn(Optional.of(user));

        authService.resendCourierActivation(" Courier@Example.com ");

        ArgumentCaptor<String> messageBody = ArgumentCaptor.forClass(String.class);
        verify(activationEmailSender).send(anyString(), eq(user.getEmail()), eq(user.getFirstName()),
            eq("Activate your VeltrizKart account"), messageBody.capture());
        assertTrue(messageBody.getValue().contains("/activate?token="));
    }

    @Test
    void validActivationEnablesEmailAndSendsSuccessMessage() {
        String token = "single-use-test-token";
        User user = customerUser(false);
        user.setEmailVerificationTokenHash(hashToken(token));
        user.setEmailVerificationExpiresAt(OffsetDateTime.now().plusHours(1));
        when(userRepository.findByEmailVerificationTokenHash(hashToken(token))).thenReturn(Optional.of(user));

        authService.activateAccount(token);

        assertTrue(user.isEmailVerified());
        assertNull(user.getEmailVerificationTokenHash());
        assertNull(user.getEmailVerificationExpiresAt());
        verify(activationEmailSender).send(
            "no-reply@shop.example", user.getEmail(), user.getFirstName(),
            "Your VeltrizKart account is activated",
            "Hello " + user.getFirstName() + ",\n\n"
                + "Your VeltrizKart account has been successfully activated. You can now sign in.");
    }

    @Test
    void expiredActivationTokenDoesNotActivateOrSendMail() {
        String token = "expired-test-token";
        User user = customerUser(false);
        user.setEmailVerificationTokenHash(hashToken(token));
        user.setEmailVerificationExpiresAt(OffsetDateTime.now().minusMinutes(1));
        when(userRepository.findByEmailVerificationTokenHash(hashToken(token))).thenReturn(Optional.of(user));

        assertThrows(AuthService.InvalidActivationTokenException.class,
                () -> authService.activateAccount(token));

        assertFalse(user.isEmailVerified());
        assertEquals(hashToken(token), user.getEmailVerificationTokenHash());
        org.mockito.Mockito.verifyNoInteractions(activationEmailSender);
    }

    @Test
    void unknownActivationTokenDoesNotSendMail() {
        when(userRepository.findByEmailVerificationTokenHash(any())).thenReturn(Optional.empty());

        assertThrows(AuthService.InvalidActivationTokenException.class,
                () -> authService.activateAccount("unknown-token"));

        org.mockito.Mockito.verifyNoInteractions(activationEmailSender);
    }

    private static User customerUser(boolean emailVerified) {
        User user = new User();
        user.setEmail("customer@example.com");
        user.setFirstName("Customer");
        user.setEmailVerified(emailVerified);
        Role role = new Role();
        role.setName("CUSTOMER");
        user.getRoles().add(role);
        return user;
    }

    private static Authentication authenticatedUser(String email) {
        UserDetails principal = org.springframework.security.core.userdetails.User
                .withUsername(email)
                .password("encoded")
                .authorities("ROLE_CUSTOMER")
                .build();
        return new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
    }

    private static String hashToken(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
