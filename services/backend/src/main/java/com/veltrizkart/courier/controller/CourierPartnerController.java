package com.veltrizkart.courier.controller;

import java.util.List;
import java.util.Map;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.veltrizkart.courier.dto.CourierAvailabilityRequest;
import com.veltrizkart.courier.dto.CourierApplicationResponse;
import com.veltrizkart.courier.dto.CourierDeliveryResponse;
import com.veltrizkart.courier.dto.CourierPartnerProfileRequest;
import com.veltrizkart.courier.dto.CourierPartnerProfileResponse;
import com.veltrizkart.courier.dto.CourierPartnerRegistrationRequest;
import com.veltrizkart.courier.service.CourierApplicationService;
import com.veltrizkart.courier.service.CourierPartnerService;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;

@RestController
@RequestMapping("/api/courier")
public class CourierPartnerController {
    private final CourierPartnerService partnerService;
    private final CourierApplicationService applicationService;

    public CourierPartnerController(
            CourierPartnerService partnerService,
            CourierApplicationService applicationService) {
        this.partnerService = partnerService;
        this.applicationService = applicationService;
    }

    @PostMapping("/applications")
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.CREATED)
    public CourierApplicationResponse register(
            @Valid @RequestBody CourierPartnerRegistrationRequest request) {
        return applicationService.register(request);
    }

    @GetMapping("/application")
    public CourierApplicationResponse application(Authentication authentication) {
        return applicationService.getApplication(authentication.getName());
    }

    @GetMapping("/deliveries")
    public List<CourierDeliveryResponse> deliveries(Authentication authentication) {
        return partnerService.getDeliveries(authentication.getName());
    }

    @GetMapping("/profile")
    public CourierPartnerProfileResponse profile(Authentication authentication) {
        return partnerService.getProfile(authentication.getName());
    }

    @PutMapping("/profile")
    public CourierPartnerProfileResponse updateProfile(
            Authentication authentication,
            @Valid @RequestBody CourierPartnerProfileRequest request) {
        return partnerService.updateProfile(authentication.getName(), request);
    }

    @GetMapping("/availability")
    public Map<String, Boolean> availability(Authentication authentication) {
        return Map.of("available", partnerService.getAvailability(authentication.getName()));
    }

    @PatchMapping("/availability")
    public Map<String, Boolean> setAvailability(
            Authentication authentication,
            @Valid @RequestBody CourierAvailabilityRequest request) {
        return Map.of("available", partnerService.setAvailability(
                authentication.getName(), request.available()));
    }

    @PostMapping("/deliveries/{assignmentId}/courier-payment")
    public Map<String, String> confirmCourierPayment(
            Authentication authentication,
            @org.springframework.web.bind.annotation.PathVariable Long assignmentId) {
        partnerService.confirmCourierPayment(authentication.getName(), assignmentId);
        return Map.of("message", "Seller's direct courier payment confirmed.");
    }

    @PostMapping("/deliveries/{assignmentId}/pickup")
    public Map<String, String> confirmPickup(
            Authentication authentication,
            @org.springframework.web.bind.annotation.PathVariable Long assignmentId) {
        partnerService.confirmPickup(authentication.getName(), assignmentId);
        return Map.of("message", "Pickup confirmed.");
    }

    @PostMapping("/deliveries/{assignmentId}/out-for-delivery")
    public Map<String, String> markOutForDelivery(
            Authentication authentication,
            @org.springframework.web.bind.annotation.PathVariable Long assignmentId) {
        partnerService.markOutForDelivery(authentication.getName(), assignmentId);
        return Map.of("message", "Order marked out for delivery.");
    }

    @PostMapping("/deliveries/{assignmentId}/delivered")
    public Map<String, String> confirmDelivery(
            Authentication authentication,
            @org.springframework.web.bind.annotation.PathVariable Long assignmentId,
            @RequestParam("otp") String otp,
            @RequestPart("photo") MultipartFile photo) {
        partnerService.confirmDelivery(authentication.getName(), assignmentId, otp, photo);
        return Map.of("message", "Delivery confirmed.");
    }
}
