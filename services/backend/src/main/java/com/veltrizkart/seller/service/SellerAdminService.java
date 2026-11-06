package com.veltrizkart.seller.service;

import java.time.OffsetDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.veltrizkart.seller.dto.UpdateSellerProfileRequest;
import com.veltrizkart.seller.entity.Seller;
import com.veltrizkart.seller.repository.SellerRepository;

@Service
@Transactional
public class SellerAdminService {
    private final SellerRepository sellerRepository;
    private final SellerProfileService sellerProfileService;

    public SellerAdminService(SellerRepository sellerRepository, SellerProfileService sellerProfileService) {
        this.sellerRepository = sellerRepository;
        this.sellerProfileService = sellerProfileService;
    }

    @Transactional(readOnly = true)
    public List<AdminSellerResponse> getSellers() {
        return sellerRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public AdminSellerResponse getSeller(Long sellerId) {
        return sellerRepository.findById(sellerId)
                .map(this::toResponse)
                .orElseThrow(() -> new IllegalArgumentException("Seller account not found"));
    }

    public AdminSellerResponse updateSeller(Long sellerId, UpdateSellerProfileRequest request) {
        Seller seller = sellerRepository.findById(sellerId)
                .orElseThrow(() -> new IllegalArgumentException("Seller account not found"));
        sellerProfileService.updateProfile(seller.getUser().getId(), request);
        return getSeller(sellerId);
    }

    public void updateStatus(Long userId, Seller.SellerStatus status) {
        Seller seller = sellerRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalArgumentException("Seller account not found"));
        seller.setStatus(status);
        seller.getUser().setEnabled(status == Seller.SellerStatus.ACTIVE);
        sellerRepository.save(seller);
    }

    private AdminSellerResponse toResponse(Seller seller) {
        return new AdminSellerResponse(
                seller.getId(), seller.getUser().getId(),
                seller.getUser().getFirstName(), seller.getUser().getLastName(),
                seller.getUser().getEmail(), seller.getUser().getPhone(),
                seller.getShopName(), seller.getContactPerson(), seller.getPhone(),
                seller.getBusinessEmail(), seller.getAddressLine1(), seller.getAddressLine2(),
                seller.getCity(), seller.getState(), seller.getPostalCode(), seller.getCountry(),
                seller.getDescription(), seller.getPayoutMethod(), seller.getPayoutDestinationMasked(),
                seller.getStatus(), seller.getUser().isEnabled(),
                seller.getCreatedAt(), seller.getUpdatedAt());
    }

    public record AdminSellerResponse(
            Long id, Long userId, String accountFirstName, String accountLastName,
            String accountEmail, String accountPhone,
            String shopName, String contactPerson, String phone, String businessEmail,
            String addressLine1, String addressLine2, String city, String state,
            String postalCode, String country, String description,
            String payoutMethod, String payoutDestinationMasked,
            Seller.SellerStatus status, boolean enabled,
            OffsetDateTime createdAt, OffsetDateTime updatedAt) { }
}