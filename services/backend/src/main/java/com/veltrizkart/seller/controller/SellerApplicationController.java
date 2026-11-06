package com.veltrizkart.seller.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.veltrizkart.seller.dto.CreateSellerApplicationRequest;
import com.veltrizkart.seller.dto.OnboardSellerRequest;
import com.veltrizkart.seller.dto.SellerApplicationResponse;
import com.veltrizkart.seller.service.SellerApplicationService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin/seller-applications")
public class SellerApplicationController {

    private final SellerApplicationService sellerApplicationService;

    public SellerApplicationController(
            SellerApplicationService sellerApplicationService) {

        this.sellerApplicationService = sellerApplicationService;
        }

    @PostMapping
    public ResponseEntity<SellerApplicationResponse> createApplication(
            @Valid @RequestBody CreateSellerApplicationRequest request) {

        return ResponseEntity.status(201).body(
                sellerApplicationService.createApplication(
                        request
                )
        );
    }

        @PostMapping("/onboard")
        public ResponseEntity<SellerApplicationResponse> onboardSeller(@Valid @RequestBody OnboardSellerRequest request) {
                return ResponseEntity.status(201).body(sellerApplicationService.onboardSeller(request));
        }

    @GetMapping("/pending")
    public ResponseEntity<List<SellerApplicationResponse>> getPendingApplications() {
        return ResponseEntity.ok(
                sellerApplicationService.getPendingApplications()
        );
    }

    @GetMapping
    public ResponseEntity<List<SellerApplicationResponse>> getAllApplications() {
        return ResponseEntity.ok(
                sellerApplicationService.getAllApplications()
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<SellerApplicationResponse> getApplicationById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                sellerApplicationService.getApplicationById(id)
        );
    }

    @PostMapping("/{id}/approve")
    public ResponseEntity<SellerApplicationResponse> approveApplication(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                sellerApplicationService.approveApplication(id)
        );
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<SellerApplicationResponse> rejectApplication(
            @PathVariable Long id,
            @Valid
            @RequestBody RejectSellerApplicationRequest request) {

        return ResponseEntity.ok(
                sellerApplicationService.rejectApplication(
                        id,
                        request.rejectionReason()
                )
        );
    }

    public record RejectSellerApplicationRequest(
            @jakarta.validation.constraints.NotBlank
            String rejectionReason
    ) {
    }
}