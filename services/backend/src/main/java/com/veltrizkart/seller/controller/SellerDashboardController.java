package com.veltrizkart.seller.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.veltrizkart.seller.dto.SellerRevenueResponse;
import com.veltrizkart.seller.service.SellerDashboardService;
import com.veltrizkart.user.entity.User;
import com.veltrizkart.user.repository.UserRepository;

@RestController
@RequestMapping("/api/seller/dashboard")
public class SellerDashboardController {

    private final SellerDashboardService sellerDashboardService;
    private final UserRepository userRepository;

    public SellerDashboardController(SellerDashboardService sellerDashboardService, UserRepository userRepository) {
        this.sellerDashboardService = sellerDashboardService;
        this.userRepository = userRepository;
    }

    @GetMapping("/revenue")
    public ResponseEntity<SellerRevenueResponse> getRevenue(Authentication authentication) {
        User user = userRepository.findByEmail(authentication.getName())
            .orElseThrow(() -> new IllegalArgumentException("User not found"));
        return ResponseEntity.ok(sellerDashboardService.getSellerRevenue(user.getId()));
    }

    @GetMapping("/payouts/history")
    public ResponseEntity<java.util.List<com.veltrizkart.seller.dto.SellerPayoutHistoryResponse>> getPayoutHistory(Authentication authentication) {
        User user = userRepository.findByEmail(authentication.getName())
            .orElseThrow(() -> new IllegalArgumentException("User not found"));
        return ResponseEntity.ok(sellerDashboardService.getPayoutHistory(user.getId()));
    }
}
