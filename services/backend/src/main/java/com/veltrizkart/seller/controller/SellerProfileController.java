package com.veltrizkart.seller.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.veltrizkart.seller.dto.SellerProfileResponse;
import com.veltrizkart.seller.dto.UpdateSellerProfileRequest;
import com.veltrizkart.seller.service.SellerProfileService;
import com.veltrizkart.user.entity.User;
import com.veltrizkart.user.repository.UserRepository;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/seller")
public class SellerProfileController {

    private final SellerProfileService sellerProfileService;
    private final UserRepository userRepository;

    public SellerProfileController(SellerProfileService sellerProfileService, UserRepository userRepository) {
        this.sellerProfileService = sellerProfileService;
        this.userRepository = userRepository;
    }

    @GetMapping("/profile")
    public ResponseEntity<SellerProfileResponse> getProfile(Authentication authentication) {
        User user = userRepository.findByEmail(authentication.getName())
            .orElseThrow(() -> new IllegalArgumentException("User not found"));
        return ResponseEntity.ok(sellerProfileService.getProfile(user.getId()));
    }

    @PutMapping("/profile")
    public ResponseEntity<SellerProfileResponse> updateProfile(
            Authentication authentication,
            @Valid @RequestBody UpdateSellerProfileRequest request) {
        User user = userRepository.findByEmail(authentication.getName())
            .orElseThrow(() -> new IllegalArgumentException("User not found"));
        return ResponseEntity.ok(sellerProfileService.updateProfile(user.getId(), request));
    }
}
