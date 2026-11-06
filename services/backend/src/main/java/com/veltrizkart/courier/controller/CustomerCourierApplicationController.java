package com.veltrizkart.courier.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.veltrizkart.courier.dto.CourierApplicationRequest;
import com.veltrizkart.courier.dto.CourierApplicationResponse;
import com.veltrizkart.courier.service.CourierApplicationService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/customer/courier-applications")
public class CustomerCourierApplicationController {
    private final CourierApplicationService applicationService;

    public CustomerCourierApplicationController(CourierApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @PostMapping
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.CREATED)
    public CourierApplicationResponse submit(
            Authentication authentication,
            @Valid @RequestBody CourierApplicationRequest request) {
        return applicationService.submit(authentication.getName(), request);
    }
}
