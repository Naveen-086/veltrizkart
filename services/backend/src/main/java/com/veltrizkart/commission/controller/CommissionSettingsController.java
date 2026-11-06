package com.veltrizkart.commission.controller;

import java.math.BigDecimal;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.veltrizkart.commission.dto.CommissionRateRequest;
import com.veltrizkart.commission.entity.PlatformSetting;
import com.veltrizkart.commission.repository.PlatformSettingRepository;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin/settings/commission")
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class CommissionSettingsController {
    private final PlatformSettingRepository settingRepository;

    public CommissionSettingsController(PlatformSettingRepository settingRepository) {
        this.settingRepository = settingRepository;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public CommissionRateResponse getCommissionRate() {
        return settingRepository.findFirstByOrderByIdAsc()
                .map(setting -> new CommissionRateResponse(setting.getCommissionRate()))
                .orElseThrow(() -> new IllegalStateException("Commission setting not found"));
    }

    @PutMapping
    @Transactional
    public CommissionRateResponse updateCommissionRate(@Valid @RequestBody CommissionRateRequest request) {
        PlatformSetting setting = settingRepository.findFirstByOrderByIdAsc()
                .orElseThrow(() -> new IllegalStateException("Commission setting not found"));
        setting.setCommissionRate(request.commissionRate());
        settingRepository.save(setting);
        return new CommissionRateResponse(setting.getCommissionRate());
    }

    public record CommissionRateResponse(BigDecimal commissionRate) { }
}
