package com.veltrizkart.seller.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.veltrizkart.seller.service.SettlementService;
import com.veltrizkart.seller.service.SettlementService.SellerEarningsSummary;
import com.veltrizkart.seller.service.SettlementService.SettlementRequest;
import com.veltrizkart.seller.service.SettlementService.SettlementResponse;

@RestController
public class SettlementController {

    private final SettlementService settlementService;

    public SettlementController(SettlementService settlementService) {
        this.settlementService = settlementService;
    }

    // ===== ADMIN ENDPOINTS =====

    /** Admin: initiate one Cashfree payout per paid, delivered seller order. */
    @PostMapping("/api/admin/settlements")
    public ResponseEntity<List<SettlementResponse>> createSettlement(
            Authentication auth,
            @RequestBody SettlementRequest request) {
        return ResponseEntity.status(201).body(settlementService.createSettlement(auth.getName(), request));
    }

    /** Admin: reconcile an asynchronous Cashfree payout status. */
    @PostMapping("/api/admin/settlements/{id}/refresh")
    public ResponseEntity<SettlementResponse> refreshSettlement(@PathVariable Long id) {
        return ResponseEntity.ok(settlementService.refreshSettlementStatus(id));
    }

    /** Admin: list all settlements across all sellers */
    @GetMapping("/api/admin/settlements")
    public ResponseEntity<List<SettlementResponse>> getAllSettlements() {
        return ResponseEntity.ok(settlementService.getAllSettlements());
    }

    /** Admin: earnings summary for all sellers */
    @GetMapping("/api/admin/settlements/earnings")
    public ResponseEntity<List<SellerEarningsSummary>> getAllEarnings() {
        return ResponseEntity.ok(settlementService.getAllSellerEarnings());
    }

    // ===== SELLER ENDPOINTS =====

    /** Seller: my settlement history */
    @GetMapping("/api/seller/settlements")
    public ResponseEntity<List<SettlementResponse>> mySettlements(Authentication auth) {
        return ResponseEntity.ok(settlementService.getMySettlements(auth.getName()));
    }

    /** Seller: my earnings breakdown (gross / commission / net / settled / pending) */
    @GetMapping("/api/seller/earnings")
    public ResponseEntity<SellerEarningsSummary> myEarnings(Authentication auth) {
        return ResponseEntity.ok(settlementService.getMyEarnings(auth.getName()));
    }
}
