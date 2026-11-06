package com.veltrizkart.seller.service;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.veltrizkart.seller.dto.SellerProfileResponse;
import com.veltrizkart.seller.dto.UpdateSellerProfileRequest;
import com.veltrizkart.seller.entity.Seller;
import com.veltrizkart.seller.repository.SellerRepository;
import com.veltrizkart.user.entity.User;

@ExtendWith(MockitoExtension.class)
class SellerProfileServiceTest {

    @Mock
    private SellerRepository sellerRepository;

    @Mock
    private CashfreePayoutService cashfreePayoutService;

    private SellerProfileService service;

    @BeforeEach
    void setUp() {
        service = new SellerProfileService(sellerRepository, cashfreePayoutService);
    }

    @Test
    void getProfileReturnsSellerDetailsForAuthenticatedUser() {
        User user = new User();
        Seller seller = new Seller();
        seller.setUser(user);
        seller.setShopName("North Star Foods");
        seller.setContactPerson("Asha Verma");
        seller.setPhone("9876543210");
        seller.setBusinessEmail("asha@northstarfoods.in");
        seller.setAddressLine1("20 Market Road");
        seller.setAddressLine2("Near City Circle");
        seller.setCity("Bengaluru");
        seller.setState("Karnataka");
        seller.setPostalCode("560001");
        seller.setCountry("India");
        seller.setDescription("Fresh local produce and pantry staples.");

        when(sellerRepository.findByUserId(7L)).thenReturn(Optional.of(seller));

        SellerProfileResponse profile = service.getProfile(7L);

        assertNotNull(profile);
        assertEquals("North Star Foods", profile.getShopName());
        assertEquals("Asha Verma", profile.getContactPerson());
        assertEquals("asha@northstarfoods.in", profile.getBusinessEmail());
        assertEquals("Bengaluru", profile.getCity());
    }

    @Test
    void updateProfilePersistsChangedSellerDetails() {
        User user = new User();
        ReflectionTestUtils.setField(user, "id", 7L);
        Seller seller = new Seller();
        seller.setUser(user);
        seller.setShopName("Old Shop");
        seller.setContactPerson("Old Contact");
        seller.setPhone("9999999999");
        seller.setBusinessEmail("old@example.com");
        seller.setAddressLine1("Old Street");
        seller.setCity("Old City");
        seller.setState("Old State");
        seller.setPostalCode("000000");
        seller.setCountry("India");

        UpdateSellerProfileRequest request = new UpdateSellerProfileRequest();
        request.setShopName("North Star Foods");
        request.setContactPerson("Asha Verma");
        request.setPhone("9876543210");
        request.setBusinessEmail("asha@northstarfoods.in");
        request.setAddressLine1("20 Market Road");
        request.setAddressLine2("Near City Circle");
        request.setCity("Bengaluru");
        request.setState("Karnataka");
        request.setPostalCode("560001");
        request.setCountry("India");
        request.setDescription("Fresh local produce and pantry staples.");

        when(sellerRepository.findByUserId(7L)).thenReturn(Optional.of(seller));
        when(sellerRepository.save(seller)).thenReturn(seller);

        SellerProfileResponse updated = service.updateProfile(7L, request);

        assertNotNull(updated);
        assertEquals("North Star Foods", updated.getShopName());
        assertEquals("Asha Verma", updated.getContactPerson());
        assertEquals("9876543210", updated.getPhone());
        assertEquals("Bengaluru", updated.getCity());
    }

    @Test
    void updateProfileRegistersPayoutDestinationAndReturnsOnlyMaskedValue() {
        User user = new User();
        ReflectionTestUtils.setField(user, "id", 7L);
        Seller seller = new Seller();
        seller.setUser(user);
        seller.setContactPerson("Asha Verma");
        seller.setShopName("North Star Foods");
        seller.setPhone("9876543210");
        seller.setBusinessEmail("asha@northstarfoods.in");
        seller.setAddressLine1("20 Market Road");
        seller.setCity("Bengaluru");
        seller.setState("Karnataka");
        seller.setPostalCode("560001");
        seller.setCountry("India");

        UpdateSellerProfileRequest request = new UpdateSellerProfileRequest();
        request.setShopName("North Star Foods");
        request.setContactPerson("Asha Verma");
        request.setPhone("9876543210");
        request.setBusinessEmail("asha@northstarfoods.in");
        request.setAddressLine1("20 Market Road");
        request.setCity("Bengaluru");
        request.setState("Karnataka");
        request.setPostalCode("560001");
        request.setCountry("India");
        request.setPayoutMethod("UPI");
        request.setPayoutVpa("asha@upi");

        when(sellerRepository.findByUserId(7L)).thenReturn(Optional.of(seller));
        when(cashfreePayoutService.createBeneficiary(seller, "UPI", "asha@upi", null, null))
                .thenReturn(new CashfreePayoutService.Beneficiary("VK_123", "UPI", "a***@upi"));
        when(sellerRepository.save(seller)).thenReturn(seller);

        SellerProfileResponse updated = service.updateProfile(7L, request);

        assertEquals("UPI", updated.getPayoutMethod());
        assertEquals("a***@upi", updated.getPayoutDestinationMasked());
        assertEquals("VK_123", seller.getCashfreeBeneficiaryId());
        verify(cashfreePayoutService).createBeneficiary(seller, "UPI", "asha@upi", null, null);
    }
}
