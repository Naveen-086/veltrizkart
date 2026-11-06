package com.veltrizkart.seller.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.veltrizkart.seller.dto.SellerProfileResponse;
import com.veltrizkart.seller.dto.UpdateSellerProfileRequest;
import com.veltrizkart.seller.entity.Seller;
import com.veltrizkart.seller.repository.SellerRepository;

@Service
@Transactional(readOnly = true)
public class SellerProfileService {

    private final SellerRepository sellerRepository;
    private final CashfreePayoutService cashfreePayoutService;

    public SellerProfileService(SellerRepository sellerRepository, CashfreePayoutService cashfreePayoutService) {
        this.sellerRepository = sellerRepository;
        this.cashfreePayoutService = cashfreePayoutService;
    }

    public SellerProfileResponse getProfile(Long userId) {
        Seller seller = sellerRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalStateException("Seller profile not found"));

        return toResponse(seller);
    }

    private SellerProfileResponse toResponse(Seller seller) {
        return new SellerProfileResponse(
                seller.getId(),
                seller.getUser().getId(),
                seller.getShopName(),
                seller.getContactPerson(),
                seller.getPhone(),
                seller.getBusinessEmail(),
                seller.getAddressLine1(),
                seller.getAddressLine2(),
                seller.getCity(),
                seller.getState(),
                seller.getPostalCode(),
                seller.getCountry(),
                seller.getDescription(),
                seller.getPayoutMethod(),
                seller.getPayoutDestinationMasked()
        );
    }

    @Transactional
    public SellerProfileResponse updateProfile(Long userId, UpdateSellerProfileRequest request) {
        Seller seller = sellerRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalStateException("Seller profile not found"));

        seller.setShopName(request.getShopName().trim());
        seller.setContactPerson(request.getContactPerson().trim());
        seller.setPhone(request.getPhone().trim());
        seller.setBusinessEmail(request.getBusinessEmail().trim());
        seller.setAddressLine1(request.getAddressLine1().trim());
        seller.setAddressLine2(request.getAddressLine2() != null ? request.getAddressLine2().trim() : null);
        seller.setCity(request.getCity().trim());
        seller.setState(request.getState().trim());
        seller.setPostalCode(request.getPostalCode().trim());
        seller.setCountry(request.getCountry().trim());
        seller.setDescription(request.getDescription() != null ? request.getDescription().trim() : null);

        if (request.getPayoutMethod() != null && !request.getPayoutMethod().isBlank()) {
            String method = request.getPayoutMethod().trim().toUpperCase();
            CashfreePayoutService.Beneficiary beneficiary;
            if ("UPI".equals(method)) {
                String vpa = request.getPayoutVpa() == null ? "" : request.getPayoutVpa().trim();
                if (!vpa.matches("^[A-Za-z0-9._-]+@[A-Za-z0-9.-]+$")) {
                    throw new IllegalArgumentException("Enter a valid UPI ID");
                }
                beneficiary = cashfreePayoutService.createBeneficiary(seller, method, vpa, null, null);
            } else if ("BANK".equals(method)) {
                String accountNumber = request.getBankAccountNumber() == null
                        ? "" : request.getBankAccountNumber().trim();
                String ifsc = request.getBankIfsc() == null
                        ? "" : request.getBankIfsc().trim().toUpperCase();
                if (!accountNumber.matches("^[A-Za-z0-9]{9,18}$")) {
                    throw new IllegalArgumentException("Bank account number must be 9 to 18 letters or digits");
                }
                if (!ifsc.matches("^[A-Z]{4}0[A-Z0-9]{6}$")) {
                    throw new IllegalArgumentException("Enter a valid 11-character IFSC code");
                }
                beneficiary = cashfreePayoutService.createBeneficiary(
                        seller, method, null, accountNumber, ifsc);
            } else {
                throw new IllegalArgumentException("Payout method must be UPI or BANK");
            }
            seller.setPayoutMethod(beneficiary.method());
            seller.setCashfreeBeneficiaryId(beneficiary.id());
            seller.setPayoutDestinationMasked(beneficiary.maskedDestination());
        }

        Seller updated = sellerRepository.save(seller);
        return toResponse(updated);
    }
}
