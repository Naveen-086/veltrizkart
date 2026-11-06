package com.veltrizkart.courier.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.veltrizkart.courier.dto.CourierApplicationRequest;
import com.veltrizkart.courier.dto.CourierApplicationResponse;
import com.veltrizkart.courier.dto.CourierPartnerRegistrationRequest;
import com.veltrizkart.courier.dto.AdminCourierPartnerResponse;
import com.veltrizkart.courier.entity.CourierApplication;
import com.veltrizkart.courier.entity.CourierApplication.Status;
import com.veltrizkart.courier.entity.CourierPartner;
import com.veltrizkart.courier.repository.CourierApplicationRepository;
import com.veltrizkart.courier.repository.CourierPartnerRepository;
import com.veltrizkart.auth.service.AuthService;
import com.veltrizkart.user.entity.Role;
import com.veltrizkart.user.entity.User;
import com.veltrizkart.user.repository.RoleRepository;
import com.veltrizkart.user.repository.UserRepository;

@Service
public class CourierApplicationService {
    private static final Logger logger = LoggerFactory.getLogger(CourierApplicationService.class);
    private final CourierApplicationRepository applicationRepository;
    private final CourierPartnerRepository partnerRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;

    public CourierApplicationService(
            CourierApplicationRepository applicationRepository,
            CourierPartnerRepository partnerRepository,
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            AuthService authService) {
        this.applicationRepository = applicationRepository;
        this.partnerRepository = partnerRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.authService = authService;
    }

    @Transactional
    public CourierApplicationResponse register(CourierPartnerRegistrationRequest request) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateCourierAccountException(
                    "An account already uses this email. Sign in at the courier portal and request an activation link, "
                            + "or use a different email for this separate courier account.");
        }

        Role applicantRole = roleRepository.findByName("COURIER_APPLICANT")
                .orElseThrow(() -> new IllegalStateException("COURIER_APPLICANT role not found"));
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName() == null ? null : request.lastName().trim());
        user.setPhone(request.phone().trim());
        user.setEnabled(true);
        user.setEmailVerified(false);
        user.getRoles().add(applicantRole);
        userRepository.save(user);

        String contactName = request.contactName() == null || request.contactName().isBlank()
                ? (request.firstName().trim()
                        + (request.lastName() == null || request.lastName().isBlank()
                                ? "" : " " + request.lastName().trim()))
                : request.contactName().trim();
        String businessName = request.businessName() == null || request.businessName().isBlank()
                ? contactName
                : request.businessName().trim();

        CourierApplication application = new CourierApplication();
        application.setUser(user);
        application.setBusinessName(businessName);
        application.setContactName(contactName);
        application.setPhone(request.phone().trim());
        application.setServiceAddress(request.serviceAddress().trim());
        application.setServiceCity(request.serviceCity().trim());
        application.setServiceState(request.serviceState().trim());
        application.setLatitude(request.latitude());
        application.setLongitude(request.longitude());
        application.setStatus(Status.PENDING);
        CourierApplication savedApplication = applicationRepository.save(application);
        boolean activationEmailSent = false;
        try {
            authService.sendCourierActivationLink(user);
            activationEmailSent = true;
        } catch (MailException | AuthService.EmailConfigurationException exception) {
            logger.warn("Courier account created but activation email could not be sent for {}",
                    user.getEmail(), exception);
        }
        return CourierApplicationResponse.from(savedApplication, activationEmailSent);
    }

    @Transactional
    public CourierApplicationResponse submit(String email, CourierApplicationRequest request) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        if (user.getRoles().stream().noneMatch(role -> "COURIER_APPLICANT".equals(role.getName()))) {
            throw new IllegalStateException("Courier applications require a separate courier partner account.");
        }
        if (user.getRoles().stream().anyMatch(role -> "COURIER_PARTNER".equals(role.getName()))) {
            throw new IllegalStateException("This account is already an approved courier partner.");
        }

        CourierApplication application = applicationRepository.findByUserId(user.getId())
                .orElseGet(CourierApplication::new);
        if (application.getId() != null && application.getStatus() != Status.REJECTED) {
            throw new IllegalStateException("A courier partner application is already being reviewed or approved.");
        }

        application.setUser(user);
        application.setBusinessName(request.businessName().trim());
        application.setContactName(request.contactName().trim());
        application.setPhone(request.phone().trim());
        application.setServiceAddress(request.serviceAddress().trim());
        application.setServiceCity(request.serviceCity().trim());
        application.setServiceState(request.serviceState().trim());
        application.setLatitude(request.latitude());
        application.setLongitude(request.longitude());
        application.setStatus(Status.PENDING);
        return CourierApplicationResponse.from(applicationRepository.save(application));
    }

    @Transactional(readOnly = true)
    public List<CourierApplicationResponse> getPendingApplications() {
        return applicationRepository.findByStatusOrderByCreatedAtAsc(Status.PENDING)
                .stream().map(CourierApplicationResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<AdminCourierPartnerResponse> getApprovedPartners() {
        return partnerRepository.findAll().stream()
                .map(AdminCourierPartnerResponse::from)
                .toList();
    }

    @Transactional
    public AdminCourierPartnerResponse setPartnerActive(Long partnerId, boolean active) {
        CourierPartner partner = partnerRepository.findById(partnerId)
                .orElseThrow(() -> new IllegalArgumentException("Courier partner not found."));
        partner.setActive(active);
        if (!active) {
            partner.setAvailable(false);
        }
        return AdminCourierPartnerResponse.from(partnerRepository.save(partner));
    }

    @Transactional
    public CourierApplicationResponse approve(Long applicationId) {
        CourierApplication application = pendingApplication(applicationId);
        Role courierRole = roleRepository.findByName("COURIER_PARTNER")
                .orElseThrow(() -> new IllegalStateException("COURIER_PARTNER role not found"));
        Role applicantRole = roleRepository.findByName("COURIER_APPLICANT")
                .orElseThrow(() -> new IllegalStateException("COURIER_APPLICANT role not found"));
        User user = application.getUser();
        user.getRoles().remove(applicantRole);
        user.getRoles().add(courierRole);
        userRepository.save(user);

        CourierPartner partner = new CourierPartner();
        partner.setUser(user);
        partner.setBusinessName(application.getBusinessName());
        partner.setContactName(application.getContactName());
        partner.setPhone(application.getPhone());
        partner.setServiceAddress(application.getServiceAddress());
        partner.setServiceCity(application.getServiceCity());
        partner.setServiceState(application.getServiceState());
        partner.setLatitude(application.getLatitude());
        partner.setLongitude(application.getLongitude());
        partner.setAvailable(true);
        partner.setActive(true);
        partnerRepository.save(partner);

        application.setStatus(Status.APPROVED);
        return CourierApplicationResponse.from(applicationRepository.save(application));
    }

    @Transactional
    public CourierApplicationResponse reject(Long applicationId) {
        CourierApplication application = pendingApplication(applicationId);
        application.setStatus(Status.REJECTED);
        return CourierApplicationResponse.from(applicationRepository.save(application));
    }

    private CourierApplication pendingApplication(Long applicationId) {
        CourierApplication application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new IllegalArgumentException("Courier application not found"));
        if (application.getStatus() != Status.PENDING) {
            throw new IllegalStateException("Only pending courier applications can be reviewed.");
        }
        return application;
    }

    @Transactional(readOnly = true)
    public CourierApplicationResponse getApplication(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        if (user.getRoles().stream().noneMatch(role ->
                "COURIER_APPLICANT".equals(role.getName()) || "COURIER_PARTNER".equals(role.getName()))) {
            throw new IllegalStateException("Courier application not found.");
        }
        return applicationRepository.findByUserId(user.getId())
                .map(CourierApplicationResponse::from)
                .orElseThrow(() -> new IllegalStateException("Courier application not found."));
    }
}
