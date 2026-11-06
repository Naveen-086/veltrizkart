package com.veltrizkart.security;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.veltrizkart.user.entity.Role;
import com.veltrizkart.user.entity.User;
import com.veltrizkart.user.repository.RoleRepository;
import com.veltrizkart.user.repository.UserRepository;

@Component
@Profile("prod")
public class ProductionAdminBootstrap implements ApplicationRunner {

    private static final String DEFAULT_ADMIN_EMAIL = "admin@veltrizkart.com";
    private static final Set<String> ADMIN_ROLES = Set.of("ADMIN", "SUPER_ADMIN");

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final String initialAdminEmail;
    private final String initialAdminPassword;

    public ProductionAdminBootstrap(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            @Value("${INITIAL_ADMIN_EMAIL:}") String initialAdminEmail,
            @Value("${INITIAL_ADMIN_PASSWORD:}") String initialAdminPassword) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.initialAdminEmail = initialAdminEmail;
        this.initialAdminPassword = initialAdminPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        boolean hasEmail = StringUtils.hasText(initialAdminEmail);
        boolean hasPassword = StringUtils.hasText(initialAdminPassword);

        if (hasEmail != hasPassword) {
            throw new IllegalStateException(
                    "Set both INITIAL_ADMIN_EMAIL and INITIAL_ADMIN_PASSWORD for production bootstrap");
        }

        if (!hasEmail) {
            boolean defaultAdminEnabled = userRepository.findByEmail(DEFAULT_ADMIN_EMAIL)
                    .filter(User::isEnabled)
                    .filter(this::hasAdminRole)
                    .isPresent();
            if (defaultAdminEnabled || userRepository.findEnabledUsersByRoleNames(ADMIN_ROLES).isEmpty()) {
                throw new IllegalStateException(
                        "Configure a secure initial production administrator before starting the application");
            }
            return;
        }

        String email = initialAdminEmail.trim().toLowerCase(Locale.ROOT);
        if (email.length() > 255 || !email.contains("@")) {
            throw new IllegalStateException("INITIAL_ADMIN_EMAIL must be a valid email address");
        }
        int passwordBytes = initialAdminPassword.getBytes(StandardCharsets.UTF_8).length;
        if (passwordBytes < 16 || passwordBytes > 72) {
            throw new IllegalStateException(
                    "INITIAL_ADMIN_PASSWORD must be between 16 and 72 UTF-8 bytes");
        }

        Role adminRole = roleRepository.findByName("ADMIN")
                .orElseThrow(() -> new IllegalStateException("ADMIN role is missing"));
        User admin = userRepository.findByEmail(email).orElseGet(User::new);
        if (admin.getId() != null && !hasAdminRole(admin)) {
            throw new IllegalStateException(
                    "INITIAL_ADMIN_EMAIL belongs to an account that is not an administrator");
        }

        admin.setEmail(email);
        admin.setPasswordHash(passwordEncoder.encode(initialAdminPassword));
        admin.setFirstName(admin.getId() == null ? "Platform" : admin.getFirstName());
        admin.setLastName(admin.getId() == null ? "Administrator" : admin.getLastName());
        admin.setEnabled(true);
        admin.setEmailVerified(true);
        admin.getRoles().add(adminRole);
        userRepository.save(admin);

        if (!email.equalsIgnoreCase(DEFAULT_ADMIN_EMAIL)) {
            userRepository.findByEmail(DEFAULT_ADMIN_EMAIL)
                    .filter(this::hasAdminRole)
                    .ifPresent(defaultAdmin -> {
                        defaultAdmin.setEnabled(false);
                        userRepository.save(defaultAdmin);
                    });
        }
    }

    private boolean hasAdminRole(User user) {
        return user.getRoles().stream().anyMatch(role -> ADMIN_ROLES.contains(role.getName()));
    }
}
