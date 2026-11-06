package com.veltrizkart.user.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;
import com.veltrizkart.user.dto.AdminUserRequest;
import com.veltrizkart.user.dto.AdminUserResponse;
import com.veltrizkart.user.service.AdminUserService;
import org.springframework.web.bind.annotation.ExceptionHandler;

@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {

    private final AdminUserService adminUserService;

    public AdminUserController(AdminUserService adminUserService) {
        this.adminUserService = adminUserService;
    }

    @PostMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<AdminUserResponse> createUser(
            @Valid @RequestBody AdminUserRequest request) {
        return ResponseEntity.status(201).body(adminUserService.createUser(request));
    }

    @org.springframework.web.bind.annotation.PutMapping("/{id}/password")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<Void> updatePassword(
            @org.springframework.web.bind.annotation.PathVariable Long id,
            @RequestBody java.util.Map<String, String> request) {
        adminUserService.updatePassword(id, request.get("password"));
        return ResponseEntity.ok().build();
    }

    @org.springframework.web.bind.annotation.GetMapping("/customers")
    public ResponseEntity<java.util.List<AdminUserResponse>> getCustomers() {
        return ResponseEntity.ok(adminUserService.getCustomers());
    }

    @org.springframework.web.bind.annotation.GetMapping("/admins")
    public ResponseEntity<java.util.List<AdminUserResponse>> getAdmins() {
        return ResponseEntity.ok(adminUserService.getAdmins());
    }

    @org.springframework.web.bind.annotation.DeleteMapping("/{id}")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<Void> deleteAdmin(
            @org.springframework.web.bind.annotation.PathVariable Long id) {
        adminUserService.deleteAdmin(id);
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<java.util.Map<String, String>> handleIllegalArgumentException(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(java.util.Map.of("message", ex.getMessage()));
    }
}
