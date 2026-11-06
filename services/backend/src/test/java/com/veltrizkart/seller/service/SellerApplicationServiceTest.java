package com.veltrizkart.seller.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.veltrizkart.seller.dto.CreateSellerApplicationRequest;
import com.veltrizkart.seller.dto.SellerApplicationResponse;
import com.veltrizkart.seller.entity.Seller;
import com.veltrizkart.seller.entity.SellerApplication;
import com.veltrizkart.seller.entity.SellerApplication.ApplicationStatus;
import com.veltrizkart.seller.exception.DuplicateSellerApplicationException;
import com.veltrizkart.seller.repository.SellerApplicationRepository;
import com.veltrizkart.seller.repository.SellerRepository;
import com.veltrizkart.user.entity.Role;
import com.veltrizkart.user.entity.User;
import com.veltrizkart.user.repository.RoleRepository;
import com.veltrizkart.user.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class SellerApplicationServiceTest {

    @Mock
    private SellerApplicationRepository sellerApplicationRepository;

    @Mock
    private SellerRepository sellerRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    private SellerApplicationService service;

    @BeforeEach
    void setUp() {
        service = new SellerApplicationService(
                sellerApplicationRepository,
                sellerRepository,
                userRepository,
                roleRepository
        );
    }

    @Test
    void createApplicationForCustomerForcesPendingStatus() {
        User customer = customer();
        CreateSellerApplicationRequest request = request(1L);

        when(userRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(sellerApplicationRepository.existsByUserId(1L)).thenReturn(false);
        when(sellerRepository.existsByUserId(1L)).thenReturn(false);
        when(sellerApplicationRepository.save(any(SellerApplication.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        SellerApplicationResponse response = service.createApplication(request);

        assertEquals(ApplicationStatus.PENDING, response.getStatus());
        assertEquals(1L, response.getUserId());
    }

    @Test
    void createApplicationRejectsDuplicateApplication() {
        User customer = customer();
        when(userRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(sellerApplicationRepository.existsByUserId(1L)).thenReturn(true);

        assertThrows(
                DuplicateSellerApplicationException.class,
                () -> service.createApplication(request(1L))
        );

        verify(sellerApplicationRepository, never()).save(any());
    }

    @Test
    void createApplicationRejectsNonCustomer() {
        User seller = new User();
        Role sellerRole = new Role();
        sellerRole.setName("SELLER");
        seller.getRoles().add(sellerRole);
        when(userRepository.findById(1L)).thenReturn(Optional.of(seller));

        assertThrows(
                RuntimeException.class,
                () -> service.createApplication(request(1L))
        );

        verify(sellerApplicationRepository, never()).save(any());
    }

    @Test
    void approveApplicationAddsSellerRoleAndCreatesSeller() {
        User customer = customer();
        SellerApplication pending = application(customer);
        Role sellerRole = new Role();
        sellerRole.setName("SELLER");

        when(sellerApplicationRepository.findById(1L)).thenReturn(Optional.of(pending));
        when(sellerRepository.existsByUserId(1L)).thenReturn(false);
        when(roleRepository.findByName("SELLER")).thenReturn(Optional.of(sellerRole));
        when(sellerApplicationRepository.save(pending)).thenReturn(pending);

        SellerApplicationResponse response = service.approveApplication(1L);

        assertEquals(ApplicationStatus.APPROVED, pending.getStatus());
        assertEquals(ApplicationStatus.APPROVED, response.getStatus());
        verify(userRepository).save(customer);
        verify(sellerRepository).save(any(Seller.class));
    }

    @Test
    void rejectApplicationStoresReason() {
        SellerApplication pending = application(customer());
        when(sellerApplicationRepository.findById(1L)).thenReturn(Optional.of(pending));
        when(sellerApplicationRepository.save(pending)).thenReturn(pending);

        SellerApplicationResponse response = service.rejectApplication(
                1L,
                "Documents are incomplete"
        );

        assertEquals(ApplicationStatus.REJECTED, pending.getStatus());
        assertEquals("Documents are incomplete", pending.getRejectionReason());
        assertEquals(ApplicationStatus.REJECTED, response.getStatus());
    }

    private User customer() {
        User customer = spy(new User());
        Role customerRole = new Role();
        lenient().when(customer.getId()).thenReturn(1L);
        customerRole.setName("CUSTOMER");
        customer.getRoles().add(customerRole);
        return customer;
    }

    private SellerApplication application(User user) {
        SellerApplication application = new SellerApplication();
        application.setUser(user);
        application.setShopName("Local Shop");
        application.setContactPerson("Shop Owner");
        application.setPhone("9876543210");
        application.setBusinessEmail("shop@example.com");
        application.setAddressLine1("Main Road");
        application.setCity("Bengaluru");
        application.setState("Karnataka");
        application.setPostalCode("560001");
        application.setCountry("India");
        application.setStatus(ApplicationStatus.PENDING);
        return application;
    }

    private CreateSellerApplicationRequest request(Long userId) {
        CreateSellerApplicationRequest request = new CreateSellerApplicationRequest();
        request.setUserId(userId);
        request.setShopName("Local Shop");
        request.setContactPerson("Shop Owner");
        request.setPhone("9876543210");
        request.setBusinessEmail("shop@example.com");
        request.setAddressLine1("Main Road");
        request.setCity("Bengaluru");
        request.setState("Karnataka");
        request.setPostalCode("560001");
        request.setCountry("India");
        return request;
    }
}
