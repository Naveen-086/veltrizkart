package com.veltrizkart.user.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.veltrizkart.user.dto.AdminUserRequest;
import com.veltrizkart.user.dto.AdminUserResponse;
import com.veltrizkart.user.entity.Role;
import com.veltrizkart.user.entity.User;
import com.veltrizkart.user.repository.RoleRepository;
import com.veltrizkart.user.repository.UserRepository;
import java.util.stream.Collectors;

@Service
public class AdminUserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminUserService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public AdminUserResponse createUser(AdminUserRequest request) {
        String email = request.getEmail().trim().toLowerCase();

        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Email is already registered");
        }

        Role requestedRole = roleRepository.findByName(request.getRole().toUpperCase())
                .orElseThrow(() -> new IllegalArgumentException("Role not found: " + request.getRole()));

        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setFirstName(request.getFirstName().trim());
        user.setLastName(request.getLastName() != null ? request.getLastName().trim() : null);
        user.setPhone(request.getPhone() != null ? request.getPhone().trim() : null);
        user.setEnabled(true);

        user.getRoles().add(requestedRole);

        // All sellers are also customers by default in most e-commerce apps
        if ("SELLER".equalsIgnoreCase(request.getRole())) {
            roleRepository.findByName("CUSTOMER").ifPresent(customerRole -> user.getRoles().add(customerRole));
        }

        User savedUser = userRepository.save(user);

        return new AdminUserResponse(
                savedUser.getId(),
                savedUser.getEmail(),
                savedUser.getFirstName(),
                savedUser.getLastName(),
                savedUser.getPhone(),
                savedUser.getRoles().stream().map(Role::getName).collect(Collectors.toList())
        );
    }

    @Transactional(readOnly = true)
    public java.util.List<AdminUserResponse> getCustomers() {
        return userRepository.findAll().stream()
                .filter(u -> u.getRoles().stream().anyMatch(r -> "CUSTOMER".equalsIgnoreCase(r.getName())))
                .map(u -> new AdminUserResponse(
                        u.getId(),
                        u.getEmail(),
                        u.getFirstName(),
                        u.getLastName(),
                        u.getPhone(),
                        u.getRoles().stream().map(Role::getName).collect(Collectors.toList())
                ))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public java.util.List<AdminUserResponse> getAdmins() {
        return userRepository.findAll().stream()
                .filter(User::isEnabled)
                .filter(u -> u.getRoles().stream().anyMatch(r -> "ADMIN".equalsIgnoreCase(r.getName()) || "SUPER_ADMIN".equalsIgnoreCase(r.getName())))
                .map(u -> new AdminUserResponse(
                        u.getId(),
                        u.getEmail(),
                        u.getFirstName(),
                        u.getLastName(),
                        u.getPhone(),
                        u.getRoles().stream().map(Role::getName).collect(Collectors.toList())
                ))
                .collect(Collectors.toList());
    }

    @Transactional
    public void updatePassword(Long userId, String newPassword) {
        if (newPassword == null || newPassword.trim().isEmpty()) {
            throw new IllegalArgumentException("Password cannot be empty");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }

    @Transactional
    public void deleteAdmin(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        // Ensure they have an admin role before deleting
        boolean isAdmin = user.getRoles().stream().anyMatch(r -> "ADMIN".equalsIgnoreCase(r.getName()) || "SUPER_ADMIN".equalsIgnoreCase(r.getName()));
        if (!isAdmin) {
            throw new IllegalArgumentException("User is not an admin");
        }
        
        // We always soft-delete admins to preserve history (e.g. settlements they processed)
        userRepository.softDeleteUser(user.getId());
    }
}
