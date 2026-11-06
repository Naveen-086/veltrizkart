package com.veltrizkart.security;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.veltrizkart.user.entity.Role;
import com.veltrizkart.user.entity.User;
import com.veltrizkart.user.repository.RoleRepository;
import com.veltrizkart.user.repository.UserRepository;

class ProductionAdminBootstrapTest {

    private static final String DEFAULT_ADMIN_EMAIL = "admin@veltrizkart.com";

    private final UserRepository userRepository = mock(UserRepository.class);
    private final RoleRepository roleRepository = mock(RoleRepository.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);

    @Test
    void createsAdminAndDisablesSeededAdminWhenConfigured() {
        Role adminRole = role("ADMIN");
        User seededAdmin = adminUser(DEFAULT_ADMIN_EMAIL, adminRole);
        when(userRepository.findByEmail("owner@example.com")).thenReturn(Optional.empty());
        when(userRepository.findByEmail(DEFAULT_ADMIN_EMAIL)).thenReturn(Optional.of(seededAdmin));
        when(roleRepository.findByName("ADMIN")).thenReturn(Optional.of(adminRole));
        when(passwordEncoder.encode("secure-password-123")).thenReturn("encoded-password");

        bootstrap(" OWNER@example.com ", "secure-password-123").run(arguments());

        verify(userRepository).save(argThat(user ->
                "owner@example.com".equals(user.getEmail())
                        && "encoded-password".equals(user.getPasswordHash())
                        && user.isEnabled()
                        && user.isEmailVerified()
                        && user.getRoles().contains(adminRole)));
        assertFalse(seededAdmin.isEnabled());
    }

    @Test
    void allowsStartupWithoutBootstrapCredentialsWhenAnEnabledAdminExists() {
        User existingAdmin = adminUser("owner@example.com", role("ADMIN"));
        when(userRepository.findByEmail(DEFAULT_ADMIN_EMAIL)).thenReturn(Optional.empty());
        when(userRepository.findEnabledUsersByRoleNames(any())).thenReturn(List.of(existingAdmin));

        assertDoesNotThrow(() -> bootstrap("", "").run(arguments()));
    }

    @Test
    void rejectsStartupWithoutBootstrapCredentialsWhenNoEnabledAdminExists() {
        when(userRepository.findByEmail(DEFAULT_ADMIN_EMAIL)).thenReturn(Optional.empty());
        when(userRepository.findEnabledUsersByRoleNames(any())).thenReturn(List.of());

        assertThrows(IllegalStateException.class, () -> bootstrap("", "").run(arguments()));
    }

    @Test
    void rejectsPartialBootstrapCredentials() {
        assertThrows(IllegalStateException.class, () -> bootstrap("owner@example.com", "").run(arguments()));
        assertThrows(IllegalStateException.class, () -> bootstrap("", "secure-password-123").run(arguments()));
    }

    @Test
    void rejectsBootstrapPasswordsOutsideEncoderLimits() {
        assertThrows(IllegalStateException.class,
                () -> bootstrap("owner@example.com", "short").run(arguments()));
        assertThrows(IllegalStateException.class,
                () -> bootstrap("owner@example.com", "x".repeat(73)).run(arguments()));
    }

    @Test
    void rejectsAnExistingNonAdminAccountForTheBootstrapEmail() {
        User existingUser = new User();
        existingUser.setEmail("owner@example.com");
        when(userRepository.findByEmail("owner@example.com")).thenReturn(Optional.of(existingUser));

        assertThrows(IllegalStateException.class,
                () -> bootstrap("owner@example.com", "secure-password-123").run(arguments()));
    }

    private ProductionAdminBootstrap bootstrap(String email, String password) {
        return new ProductionAdminBootstrap(userRepository, roleRepository, passwordEncoder, email, password);
    }

    private static DefaultApplicationArguments arguments() {
        return new DefaultApplicationArguments(new String[0]);
    }

    private static Role role(String name) {
        Role role = new Role();
        role.setName(name);
        return role;
    }

    private static User adminUser(String email, Role role) {
        User user = new User();
        user.setEmail(email);
        user.setEnabled(true);
        user.getRoles().add(role);
        return user;
    }
}
