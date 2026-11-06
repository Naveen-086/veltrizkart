package com.veltrizkart.courier.controller;

import java.util.List;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.veltrizkart.courier.dto.CourierApplicationResponse;
import com.veltrizkart.courier.dto.AdminCourierPartnerResponse;
import com.veltrizkart.courier.dto.AdminCourierPartnerStatusRequest;
import com.veltrizkart.courier.service.CourierApplicationService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin/courier-applications")
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class AdminCourierApplicationController {
    private final CourierApplicationService applicationService;

    public AdminCourierApplicationController(CourierApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @GetMapping("/pending")
    public List<CourierApplicationResponse> getPendingApplications() {
        return applicationService.getPendingApplications();
    }

    @GetMapping("/partners")
    public List<AdminCourierPartnerResponse> getApprovedPartners() {
        return applicationService.getApprovedPartners();
    }

    @PatchMapping("/partners/{partnerId}/status")
    public AdminCourierPartnerResponse setPartnerActive(
            @PathVariable Long partnerId,
            @Valid @RequestBody AdminCourierPartnerStatusRequest request) {
        return applicationService.setPartnerActive(partnerId, request.active());
    }

    @PostMapping("/{applicationId}/approve")
    public CourierApplicationResponse approve(@PathVariable Long applicationId) {
        return applicationService.approve(applicationId);
    }

    @PostMapping("/{applicationId}/reject")
    public CourierApplicationResponse reject(@PathVariable Long applicationId) {
        return applicationService.reject(applicationId);
    }
}
