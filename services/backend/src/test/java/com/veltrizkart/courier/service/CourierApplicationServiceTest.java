package com.veltrizkart.courier.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doThrow;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.mail.MailSendException;

import com.veltrizkart.courier.dto.CourierPartnerRegistrationRequest;
import com.veltrizkart.courier.entity.CourierApplication;
import com.veltrizkart.courier.entity.CourierPartner;
import com.veltrizkart.courier.repository.CourierApplicationRepository;
import com.veltrizkart.courier.repository.CourierPartnerRepository;
import com.veltrizkart.auth.service.AuthService;
import com.veltrizkart.user.entity.Role;
import com.veltrizkart.user.entity.User;
import com.veltrizkart.user.repository.RoleRepository;
import com.veltrizkart.user.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class CourierApplicationServiceTest {
    @Mock
    private CourierApplicationRepository applicationRepository;
    @Mock
    private CourierPartnerRepository partnerRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private AuthService authService;

    private CourierApplicationService service;

    @BeforeEach
    void setUp() {
        service = new CourierApplicationService(
                applicationRepository,
                partnerRepository,
                userRepository,
                roleRepository,
                passwordEncoder,
                authService);
    }

    @Test
    void registrationCreatesPendingCourierApplicantInsteadOfCustomer() {
        Role applicantRole = new Role();
        applicantRole.setName("COURIER_APPLICANT");
        when(userRepository.existsByEmail("partner@example.com")).thenReturn(false);
        when(roleRepository.findByName("COURIER_APPLICANT")).thenReturn(Optional.of(applicantRole));
        when(passwordEncoder.encode("secure-password")).thenReturn("encoded-password");
        when(applicationRepository.save(any(CourierApplication.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.register(new CourierPartnerRegistrationRequest(
                "Asha", "Rao", " Partner@Example.com ", "secure-password",
                null, null, "9000000000", "12 MG Road",
                "Bengaluru", "Karnataka",
                null, null));
        assertTrue(response.activationEmailSent());

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User savedUser = userCaptor.getValue();
        assertEquals("partner@example.com", savedUser.getEmail());
        assertEquals("encoded-password", savedUser.getPasswordHash());
        assertFalse(savedUser.isEmailVerified());
        assertEquals(1, savedUser.getRoles().size());
        assertTrue(savedUser.getRoles().contains(applicantRole));

        ArgumentCaptor<CourierApplication> applicationCaptor = ArgumentCaptor.forClass(CourierApplication.class);
        verify(applicationRepository).save(applicationCaptor.capture());
        assertEquals(CourierApplication.Status.PENDING, applicationCaptor.getValue().getStatus());
        assertEquals(savedUser, applicationCaptor.getValue().getUser());
        assertNull(applicationCaptor.getValue().getLatitude());
        assertNull(applicationCaptor.getValue().getLongitude());
        assertEquals("Bengaluru", applicationCaptor.getValue().getServiceCity());
        assertEquals("Karnataka", applicationCaptor.getValue().getServiceState());
        assertEquals("Asha Rao", applicationCaptor.getValue().getContactName());
        assertEquals("Asha Rao", applicationCaptor.getValue().getBusinessName());
        verify(authService).sendCourierActivationLink(savedUser);
    }

    @Test
    void registrationRejectsAnEmailAlreadyUsedByAnotherAccount() {
        when(userRepository.existsByEmail("customer@example.com")).thenReturn(true);

        assertThrows(DuplicateCourierAccountException.class, () -> service.register(
                new CourierPartnerRegistrationRequest(
                        "Asha", "Rao", "customer@example.com", "secure-password",
                        "Asha Deliveries", "Asha Rao", "9000000000", "12 MG Road",
                        "Bengaluru", "Karnataka",
                        null, null)));
    }

    @Test
    void registrationStillCompletesAndReportsWhenActivationEmailCannotBeSent() {
        Role applicantRole = new Role();
        applicantRole.setName("COURIER_APPLICANT");
        when(userRepository.existsByEmail("partner@example.com")).thenReturn(false);
        when(roleRepository.findByName("COURIER_APPLICANT")).thenReturn(Optional.of(applicantRole));
        when(passwordEncoder.encode("secure-password")).thenReturn("encoded-password");
        when(applicationRepository.save(any(CourierApplication.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        doThrow(new MailSendException("SMTP unavailable"))
                .when(authService).sendCourierActivationLink(any(User.class));

        var response = service.register(new CourierPartnerRegistrationRequest(
                "Asha", "Rao", "partner@example.com", "secure-password",
                "Asha Deliveries", "Asha Rao", "9000000000", "12 MG Road",
                "Bengaluru", "Karnataka",
                null, null));

        assertEquals("PENDING", response.status());
        assertFalse(response.activationEmailSent());
        verify(applicationRepository).save(any(CourierApplication.class));
    }

    @Test
    void approvalCopiesSubmittedServiceAreaToCourierPartner() {
        Role courierRole = new Role();
        courierRole.setName("COURIER_PARTNER");
        Role applicantRole = new Role();
        applicantRole.setName("COURIER_APPLICANT");
        when(roleRepository.findByName("COURIER_PARTNER")).thenReturn(Optional.of(courierRole));
        when(roleRepository.findByName("COURIER_APPLICANT")).thenReturn(Optional.of(applicantRole));

        User user = new User();
        user.setFirstName("Asha");
        user.getRoles().add(applicantRole);
        CourierApplication application = new CourierApplication();
        application.setUser(user);
        application.setBusinessName("Asha Deliveries");
        application.setContactName("Asha Rao");
        application.setPhone("9000000000");
        application.setServiceAddress("12 MG Road");
        application.setServiceCity("Bengaluru");
        application.setServiceState("Karnataka");
        application.setLatitude(12.9716);
        application.setLongitude(77.5946);
        when(applicationRepository.findById(19L)).thenReturn(Optional.of(application));
        when(applicationRepository.save(application)).thenReturn(application);

        service.approve(19L);

        ArgumentCaptor<CourierPartner> partnerCaptor = ArgumentCaptor.forClass(CourierPartner.class);
        verify(partnerRepository).save(partnerCaptor.capture());
        assertEquals("Bengaluru", partnerCaptor.getValue().getServiceCity());
        assertEquals("Karnataka", partnerCaptor.getValue().getServiceState());
    }

    @Test
    void disablingPartnerAlsoTakesThemOffline() {
        User user = new User();
        user.setFirstName("Asha");
        user.setEmail("asha@example.com");
        CourierPartner partner = new CourierPartner();
        partner.setUser(user);
        partner.setBusinessName("Asha Rao");
        partner.setContactName("Asha Rao");
        partner.setPhone("9000000000");
        partner.setServiceAddress("12 MG Road");
        partner.setServiceCity("Bengaluru");
        partner.setServiceState("Karnataka");
        partner.setAvailable(true);
        partner.setActive(true);
        when(partnerRepository.findById(7L)).thenReturn(Optional.of(partner));
        when(partnerRepository.save(partner)).thenReturn(partner);

        var response = service.setPartnerActive(7L, false);

        assertFalse(partner.isActive());
        assertFalse(partner.isAvailable());
        assertFalse(response.active());
        assertFalse(response.available());
        assertEquals("asha@example.com", response.email());
    }

    @Test
    void enablingPartnerDoesNotAutomaticallyPutThemOnline() {
        User user = new User();
        user.setFirstName("Asha");
        CourierPartner partner = new CourierPartner();
        partner.setUser(user);
        partner.setBusinessName("Asha Rao");
        partner.setContactName("Asha Rao");
        partner.setPhone("9000000000");
        partner.setServiceAddress("12 MG Road");
        partner.setServiceCity("Bengaluru");
        partner.setServiceState("Karnataka");
        partner.setAvailable(false);
        partner.setActive(false);
        when(partnerRepository.findById(7L)).thenReturn(Optional.of(partner));
        when(partnerRepository.save(partner)).thenReturn(partner);

        var response = service.setPartnerActive(7L, true);

        assertTrue(partner.isActive());
        assertFalse(partner.isAvailable());
        assertTrue(response.active());
        assertFalse(response.available());
    }
}
