package com.veltrizkart.seller.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.veltrizkart.seller.dto.UpdateSellerProfileRequest;
import com.veltrizkart.seller.entity.Seller.SellerStatus;
import com.veltrizkart.seller.service.SellerAdminService;
import com.veltrizkart.seller.service.SellerAdminService.AdminSellerResponse;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

@RestController
@RequestMapping("/api/admin/sellers")
public class SellerAdminController {
    private final SellerAdminService sellerAdminService;

    public SellerAdminController(SellerAdminService sellerAdminService) {
        this.sellerAdminService = sellerAdminService;
    }

    @GetMapping("/{sellerId}")
    public ResponseEntity<AdminSellerResponse> getSeller(@PathVariable Long sellerId) {
        return ResponseEntity.ok(sellerAdminService.getSeller(sellerId));
    }

    @PutMapping("/{sellerId}")
    public ResponseEntity<AdminSellerResponse> updateSeller(
            @PathVariable Long sellerId,
            @Valid @RequestBody UpdateSellerProfileRequest request) {
        return ResponseEntity.ok(sellerAdminService.updateSeller(sellerId, request));
    }

    @PatchMapping("/{userId}/status")
    public ResponseEntity<Void> updateStatus(@PathVariable Long userId, @Valid @RequestBody StatusRequest request) {
        sellerAdminService.updateStatus(userId, request.status());
        return ResponseEntity.noContent().build();
    }

    public record StatusRequest(@NotNull SellerStatus status) { }
}