package com.veltrizkart.seller.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.veltrizkart.seller.dto.CreateSellerApplicationRequest;
import com.veltrizkart.seller.dto.OnboardSellerRequest;
import com.veltrizkart.seller.dto.SellerApplicationResponse;
import com.veltrizkart.seller.entity.Seller;
import com.veltrizkart.seller.entity.Seller.SellerStatus;
import com.veltrizkart.seller.entity.SellerApplication;
import com.veltrizkart.seller.entity.SellerApplication.ApplicationStatus;
import com.veltrizkart.seller.exception.DuplicateSellerApplicationException;
import com.veltrizkart.seller.exception.SellerApplicationStateException;
import com.veltrizkart.seller.repository.SellerApplicationRepository;
import com.veltrizkart.seller.repository.SellerRepository;
import com.veltrizkart.user.entity.Role;
import com.veltrizkart.user.entity.User;
import com.veltrizkart.user.repository.RoleRepository;
import com.veltrizkart.user.repository.UserRepository;

@Service
@Transactional
public class SellerApplicationService {

    private final SellerApplicationRepository sellerApplicationRepository;
    private final SellerRepository sellerRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
        private final PasswordEncoder passwordEncoder;

        @Autowired
        public SellerApplicationService(
            SellerApplicationRepository sellerApplicationRepository,
            SellerRepository sellerRepository,
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder) {

        this.sellerApplicationRepository = sellerApplicationRepository;
        this.sellerRepository = sellerRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
                this.passwordEncoder = passwordEncoder;
    }

        public SellerApplicationService(
                        SellerApplicationRepository sellerApplicationRepository,
                        SellerRepository sellerRepository,
                        UserRepository userRepository,
                        RoleRepository roleRepository) {
                this(sellerApplicationRepository, sellerRepository, userRepository, roleRepository, null);
        }

        public SellerApplicationResponse onboardSeller(OnboardSellerRequest request) {
                String email = request.getEmail().trim().toLowerCase();
                if (userRepository.existsByEmail(email)) {
                        throw new IllegalArgumentException("Email is already registered");
                }
                Role customerRole = roleRepository.findByName("CUSTOMER")
                                .orElseThrow(() -> new IllegalStateException("CUSTOMER role not found"));
                User user = new User();
                user.setEmail(email);
                user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
                user.setFirstName(request.getFirstName().trim());
                user.setLastName(request.getLastName().trim());
                user.setPhone(request.getApplication().getPhone().trim());
                user.setEnabled(true);
                user.getRoles().add(customerRole);
                User savedUser = userRepository.save(user);

                CreateSellerApplicationRequest applicationRequest = new CreateSellerApplicationRequest();
                applicationRequest.setUserId(savedUser.getId());
                applicationRequest.setShopName(request.getApplication().getShopName());
                applicationRequest.setContactPerson(request.getApplication().getContactPerson());
                applicationRequest.setPhone(request.getApplication().getPhone());
                applicationRequest.setBusinessEmail(request.getApplication().getBusinessEmail());
                applicationRequest.setAddressLine1(request.getApplication().getAddressLine1());
                applicationRequest.setAddressLine2(request.getApplication().getAddressLine2());
                applicationRequest.setCity(request.getApplication().getCity());
                applicationRequest.setState(request.getApplication().getState());
                applicationRequest.setPostalCode(request.getApplication().getPostalCode());
                applicationRequest.setCountry(request.getApplication().getCountry());
                applicationRequest.setDescription(request.getApplication().getDescription());
                return createApplication(applicationRequest);
        }

        public SellerApplicationResponse createApplication(
                CreateSellerApplicationRequest request) {

        Long userId = request.getUserId();

    User user = userRepository.findById(userId)
            .orElseThrow(() ->
                    new RuntimeException("User not found"));

    /*
     * Only users with CUSTOMER role can be converted
     * into sellers through the admin onboarding process.
     */
    boolean isCustomer = user.getRoles()
            .stream()
            .anyMatch(role -> role.getName().equals("CUSTOMER"));

    if (!isCustomer) {
        throw new SellerApplicationStateException(
                "Only customer accounts can be onboarded as sellers"
        );
    }

    /*
     * Prevent duplicate applications.
     */
    if (sellerApplicationRepository.existsByUserId(userId)) {
        throw new DuplicateSellerApplicationException(
                "Seller application already exists for this user"
        );
    }

    /*
     * Prevent creating an application for an existing seller.
     */
    if (sellerRepository.existsByUserId(userId)) {
                throw new SellerApplicationStateException(
                "Seller account already exists for this user"
        );
    }

        SellerApplication application = new SellerApplication();
        application.setUser(user);
        application.setShopName(request.getShopName());
        application.setContactPerson(request.getContactPerson());
        application.setPhone(request.getPhone());
        application.setBusinessEmail(request.getBusinessEmail());
        application.setAddressLine1(request.getAddressLine1());
        application.setAddressLine2(request.getAddressLine2());
        application.setCity(request.getCity());
        application.setState(request.getState());
        application.setPostalCode(request.getPostalCode());
        application.setCountry(request.getCountry());
        application.setDescription(request.getDescription());
    application.setStatus(ApplicationStatus.PENDING);
    application.setRejectionReason(null);

        return toResponse(sellerApplicationRepository.save(application));
}

    @Transactional(readOnly = true)
    public List<SellerApplicationResponse> getPendingApplications() {

        return sellerApplicationRepository.findByStatus(
                ApplicationStatus.PENDING
        ).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<SellerApplicationResponse> getAllApplications() {
        return sellerApplicationRepository.findAll()
            .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public SellerApplicationResponse getApplicationById(Long id) {

        SellerApplication application = sellerApplicationRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Seller application not found"
                        )
                );

        return toResponse(application);
    }

        public SellerApplicationResponse approveApplication(Long id) {

        SellerApplication application = sellerApplicationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Seller application not found"));

        /*
         * Only PENDING applications can be approved.
         */
        if (application.getStatus() != ApplicationStatus.PENDING) {
            throw new RuntimeException(
                    "Only pending applications can be approved"
            );
        }

        User user = application.getUser();

        /*
         * Prevent duplicate seller accounts.
         */
        if (sellerRepository.existsByUserId(user.getId())) {
            throw new RuntimeException(
                    "Seller account already exists for this user"
            );
        }

        /*
         * Find SELLER role.
         */
        Role sellerRole = roleRepository.findByName("SELLER")
                .orElseThrow(() ->
                        new RuntimeException(
                                "SELLER role not found"
                        )
                );

        /*
         * Add SELLER role to the user.
         */
        user.getRoles().add(sellerRole);

        userRepository.save(user);

        /*
         * Create Seller account using the
         * information verified in the application.
         */
        Seller seller = new Seller();

        seller.setUser(user);

        seller.setShopName(application.getShopName());
        seller.setContactPerson(application.getContactPerson());
        seller.setPhone(application.getPhone());
        seller.setBusinessEmail(application.getBusinessEmail());

        seller.setAddressLine1(application.getAddressLine1());
        seller.setAddressLine2(application.getAddressLine2());

        seller.setCity(application.getCity());
        seller.setState(application.getState());
        seller.setPostalCode(application.getPostalCode());
        seller.setCountry(application.getCountry());

        seller.setDescription(application.getDescription());

        seller.setStatus(SellerStatus.ACTIVE);

        sellerRepository.save(seller);

        /*
         * Mark application as approved.
         */
        application.setStatus(ApplicationStatus.APPROVED);
        application.setRejectionReason(null);

        return toResponse(sellerApplicationRepository.save(application));
    }

        public SellerApplicationResponse rejectApplication(
            Long id,
            String rejectionReason) {

        SellerApplication application = sellerApplicationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Seller application not found"));

        /*
         * Only PENDING applications can be rejected.
         */
        if (application.getStatus() != ApplicationStatus.PENDING) {
            throw new RuntimeException(
                    "Only pending applications can be rejected"
            );
        }

        application.setStatus(ApplicationStatus.REJECTED);
        application.setRejectionReason(rejectionReason);

                return toResponse(sellerApplicationRepository.save(application));
    }

        private SellerApplicationResponse toResponse(SellerApplication application) {
                SellerApplicationResponse response = new SellerApplicationResponse();
                response.setId(application.getId());
                response.setUserId(application.getUser().getId());
                response.setShopName(application.getShopName());
                response.setContactPerson(application.getContactPerson());
                response.setPhone(application.getPhone());
                response.setBusinessEmail(application.getBusinessEmail());
                response.setAddressLine1(application.getAddressLine1());
                response.setAddressLine2(application.getAddressLine2());
                response.setCity(application.getCity());
                response.setState(application.getState());
                response.setPostalCode(application.getPostalCode());
                response.setCountry(application.getCountry());
                response.setDescription(application.getDescription());
                response.setStatus(application.getStatus());
                sellerRepository.findByUserId(application.getUser().getId())
                        .ifPresent(seller -> response.setSellerStatus(seller.getStatus()));
                response.setRejectionReason(application.getRejectionReason());
                response.setCreatedAt(application.getCreatedAt());
                response.setUpdatedAt(application.getUpdatedAt());
                return response;
        }
}