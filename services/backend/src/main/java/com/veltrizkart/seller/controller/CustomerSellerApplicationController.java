package com.veltrizkart.seller.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.veltrizkart.seller.dto.CreateSellerApplicationRequest;
import com.veltrizkart.seller.dto.SellerApplicationResponse;
import com.veltrizkart.seller.service.SellerApplicationService;
import com.veltrizkart.user.entity.User;
import com.veltrizkart.user.repository.UserRepository;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/customer/seller-applications")
public class CustomerSellerApplicationController {

    private final SellerApplicationService sellerApplicationService;
    private final UserRepository userRepository;

    public CustomerSellerApplicationController(
            SellerApplicationService sellerApplicationService,
            UserRepository userRepository) {
        this.sellerApplicationService = sellerApplicationService;
        this.userRepository = userRepository;
    }

    @PostMapping
    public ResponseEntity<SellerApplicationResponse> create(
            Authentication authentication,
            @Valid @RequestBody CreateSellerApplicationRequest request) {
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        request.setUserId(user.getId());
        return ResponseEntity.status(201)
                .body(sellerApplicationService.createApplication(request));
    }
}