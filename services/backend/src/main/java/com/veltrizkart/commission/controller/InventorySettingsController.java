package com.veltrizkart.commission.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.veltrizkart.commission.dto.LowStockThresholdRequest;
import com.veltrizkart.commission.entity.PlatformSetting;
import com.veltrizkart.commission.repository.PlatformSettingRepository;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/admin/settings/inventory")
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class InventorySettingsController {
    private final PlatformSettingRepository settingRepository;

    public InventorySettingsController(PlatformSettingRepository settingRepository) {
        this.settingRepository = settingRepository;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public InventorySettingsResponse getInventorySettings() {
        return settingRepository.findFirstByOrderByIdAsc()
                .map(setting -> new InventorySettingsResponse(setting.getLowStockThreshold()))
                .orElseThrow(() -> new IllegalStateException("Inventory setting not found"));
    }

    @PutMapping
    @Transactional
    public InventorySettingsResponse updateInventorySettings(
            @Valid @RequestBody LowStockThresholdRequest request) {
        PlatformSetting setting = settingRepository.findFirstByOrderByIdAsc()
                .orElseThrow(() -> new IllegalStateException("Inventory setting not found"));
        setting.setLowStockThreshold(request.lowStockThreshold());
        settingRepository.save(setting);
        return new InventorySettingsResponse(setting.getLowStockThreshold());
    }

    public record InventorySettingsResponse(int lowStockThreshold) { }
}
