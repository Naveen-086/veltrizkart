package com.veltrizkart.courier.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.veltrizkart.courier.dto.CourierDeliveryResponse;
import com.veltrizkart.courier.dto.CourierPartnerProfileRequest;
import com.veltrizkart.courier.dto.CourierPartnerProfileResponse;
import com.veltrizkart.courier.entity.CourierAssignment;
import com.veltrizkart.courier.entity.CourierPartner;
import com.veltrizkart.courier.repository.CourierAssignmentRepository;
import com.veltrizkart.courier.repository.CourierPartnerRepository;
import com.veltrizkart.user.entity.User;
import com.veltrizkart.order.entity.OrderItem;
import com.veltrizkart.order.entity.Order;
import com.veltrizkart.order.repository.OrderItemRepository;
import com.veltrizkart.order.repository.OrderRepository;
import com.veltrizkart.notification.service.NotificationService;
import com.veltrizkart.user.repository.UserRepository;
import com.veltrizkart.seller.repository.SettlementRepository;
import com.veltrizkart.product.image.service.ProductImageStorage;

@Service
public class CourierPartnerService {
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int MAX_OTP_ATTEMPTS = 5;
    private static final Logger logger = LoggerFactory.getLogger(CourierPartnerService.class);

    private final CourierPartnerRepository partnerRepository;
    private final CourierAssignmentRepository assignmentRepository;
    private final OrderItemRepository orderItemRepository;
    private final UserRepository userRepository;
    private final SettlementRepository settlementRepository;
    private final OrderRepository orderRepository;
    private final NotificationService notificationService;
    private final JavaMailSender mailSender;
    private final ProductImageStorage imageStorage;
    private final String mailFrom;

    public CourierPartnerService(
            CourierPartnerRepository partnerRepository,
            CourierAssignmentRepository assignmentRepository,
            OrderItemRepository orderItemRepository,
            UserRepository userRepository,
            SettlementRepository settlementRepository,
            OrderRepository orderRepository,
            NotificationService notificationService,
            JavaMailSender mailSender,
            ProductImageStorage imageStorage,
            @Value("${app.mail.from:}") String mailFrom) {
        this.partnerRepository = partnerRepository;
        this.assignmentRepository = assignmentRepository;
        this.orderItemRepository = orderItemRepository;
        this.userRepository = userRepository;
        this.settlementRepository = settlementRepository;
        this.orderRepository = orderRepository;
        this.notificationService = notificationService;
        this.mailSender = mailSender;
        this.imageStorage = imageStorage;
        this.mailFrom = mailFrom;
    }

    @Transactional(readOnly = true)
    public List<CourierDeliveryResponse> getDeliveries(String email) {
        Long userId = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"))
                .getId();
        if (partnerRepository.findByUserId(userId)
                .filter(CourierPartner::isActive)
                .isEmpty()) {
            return List.of();
        }
        return assignmentRepository.findByCourierPartnerUserIdOrderByAssignedAtDesc(userId)
                .stream()
                .filter(assignment -> assignment.getOrder().getStatus() == Order.OrderStatus.READY_FOR_PICKUP
                        || assignment.getOrder().getStatus() == Order.OrderStatus.SHIPPED
                        || assignment.getOrder().getStatus() == Order.OrderStatus.OUT_FOR_DELIVERY
                        || assignment.getOrder().getStatus() == Order.OrderStatus.DELIVERED)
                .map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public CourierPartnerProfileResponse getProfile(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        CourierPartner partner = getActivePartner(user.getId());
        return toProfileResponse(user, partner);
    }

    @Transactional
    public CourierPartnerProfileResponse updateProfile(String email, CourierPartnerProfileRequest request) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        CourierPartner partner = getActivePartner(user.getId());

        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName() == null || request.lastName().isBlank()
                ? null
                : request.lastName().trim());
        user.setPhone(request.phone().trim());
        partner.setBusinessName(request.businessName().trim());
        partner.setContactName(request.contactName().trim());
        partner.setPhone(request.phone().trim());
        partner.setServiceAddress(request.serviceAddress().trim());
        partner.setServiceCity(request.serviceCity().trim());
        partner.setServiceState(request.serviceState().trim());

        return toProfileResponse(user, partnerRepository.save(partner));
    }

    private CourierPartner getActivePartner(Long userId) {
        return partnerRepository.findByUserId(userId)
                .filter(CourierPartner::isActive)
                .orElseThrow(() -> new IllegalStateException("Active courier partner account not found"));
    }

    private CourierPartnerProfileResponse toProfileResponse(User user, CourierPartner partner) {
        return new CourierPartnerProfileResponse(
                partner.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                partner.getBusinessName(),
                partner.getContactName(),
                partner.getPhone(),
                partner.getServiceAddress(),
                partner.getServiceCity(),
                partner.getServiceState());
    }

    @Transactional
    public boolean setAvailability(String email, boolean available) {
        Long userId = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"))
                .getId();
        CourierPartner partner = partnerRepository.findByUserId(userId)
                .orElseThrow(() -> new IllegalStateException("Courier partner account not found"));
        if (!partner.isActive()) {
            throw new IllegalStateException("This courier partner account is inactive.");
        }
        partner.setAvailable(available);
        partnerRepository.save(partner);
        return available;
    }

    @Transactional(readOnly = true)
    public boolean getAvailability(String email) {
        Long userId = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"))
                .getId();
        return partnerRepository.findByUserId(userId)
                .filter(CourierPartner::isActive)
                .map(CourierPartner::isAvailable)
                .orElseThrow(() -> new IllegalStateException("Courier partner account not found"));
    }

    @Transactional
    public void confirmCourierPayment(String email, Long assignmentId) {
        Long userId = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"))
                .getId();
        CourierPartner partner = partnerRepository.findByUserId(userId)
                .filter(CourierPartner::isActive)
                .orElseThrow(() -> new IllegalStateException("Active courier partner account not found"));
        CourierAssignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new IllegalArgumentException("Courier assignment not found"));
        if (assignment.getCourierPartner() == null
                || !partner.getId().equals(assignment.getCourierPartner().getId())) {
            throw new IllegalArgumentException("This delivery is not assigned to your courier account.");
        }
        if (assignment.getPickedUpAt() != null) {
            throw new IllegalStateException("Courier payment must be confirmed before pickup.");
        }
        Order order = assignment.getOrder();
        if (order.getStatus() != Order.OrderStatus.READY_FOR_PICKUP
                && order.getStatus() != Order.OrderStatus.SHIPPED
                && order.getStatus() != Order.OrderStatus.OUT_FOR_DELIVERY) {
            throw new IllegalStateException("The seller has not marked this order ready for pickup.");
        }
        var settlement = findDeliverySettlement(order.getId(), assignment.getSeller().getId())
                .filter(item -> "SUCCESS".equals(item.getPayoutStatus()))
                .orElseThrow(() -> new IllegalStateException(
                        "The admin must complete the seller payout before confirming courier payment."));
        if (assignment.getDeliveryPayoutAmount() == null
                || assignment.getDeliveryPayoutAmount().signum() <= 0) {
            throw new IllegalStateException("No direct courier payment is due for this pickup.");
        }
        if ("PAID_DIRECTLY_BY_SELLER".equals(settlement.getCourierPayoutStatus())) {
            throw new IllegalStateException("Seller courier payment has already been confirmed.");
        }

        settlement.setCourierPayoutStatus("PAID_DIRECTLY_BY_SELLER");
        settlementRepository.save(settlement);
    }

    @Transactional
    public void confirmPickup(String email, Long assignmentId) {
        Long userId = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"))
                .getId();
        CourierPartner partner = partnerRepository.findByUserId(userId)
                .filter(CourierPartner::isActive)
                .orElseThrow(() -> new IllegalStateException("Active courier partner account not found"));
        CourierAssignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new IllegalArgumentException("Courier assignment not found"));
        if (assignment.getCourierPartner() == null
                || !partner.getId().equals(assignment.getCourierPartner().getId())) {
            throw new IllegalArgumentException("This delivery is not assigned to your courier account.");
        }
        if (assignment.getPickedUpAt() != null) {
            throw new IllegalStateException("This order pickup has already been confirmed.");
        }
        Order order = assignment.getOrder();
        if (order.getStatus() != Order.OrderStatus.READY_FOR_PICKUP
                && order.getStatus() != Order.OrderStatus.SHIPPED
                && order.getStatus() != Order.OrderStatus.OUT_FOR_DELIVERY) {
            throw new IllegalStateException("The seller has not marked this order ready for pickup.");
        }
        var settlement = findDeliverySettlement(order.getId(), assignment.getSeller().getId())
                .filter(item -> "SUCCESS".equals(item.getPayoutStatus()))
                .orElseThrow(() -> new IllegalStateException(
                        "The admin must complete the seller payout before courier pickup."));
        if (assignment.getDeliveryPayoutAmount() != null
                && assignment.getDeliveryPayoutAmount().signum() > 0
                && !"PAID_DIRECTLY_BY_SELLER".equals(settlement.getCourierPayoutStatus())) {
            throw new IllegalStateException(
                    "Confirm receipt of the seller's courier payment before confirming pickup.");
        }

        assignment.setPickedUpAt(java.time.OffsetDateTime.now());
        assignmentRepository.save(assignment);
        if (order.getStatus() == Order.OrderStatus.READY_FOR_PICKUP) {
            order.setStatus(Order.OrderStatus.SHIPPED);
            orderRepository.save(order);
            notificationService.orderStatusChanged(order, order.getStatus().name(), "SUCCESS");
        }
    }

    @Transactional
    public void markOutForDelivery(String email, Long assignmentId) {
        Long userId = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"))
                .getId();
        CourierPartner partner = partnerRepository.findByUserId(userId)
                .filter(CourierPartner::isActive)
                .orElseThrow(() -> new IllegalStateException("Active courier partner account not found"));
        CourierAssignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new IllegalArgumentException("Courier assignment not found"));
        if (assignment.getCourierPartner() == null
                || !partner.getId().equals(assignment.getCourierPartner().getId())) {
            throw new IllegalArgumentException("This delivery is not assigned to your courier account.");
        }
        Order order = assignment.getOrder();
        if (assignment.getOutForDeliveryAt() != null) {
            if (order.getStatus() == Order.OrderStatus.SHIPPED) {
                order.setStatus(Order.OrderStatus.OUT_FOR_DELIVERY);
                orderRepository.save(order);
                notificationService.orderStatusChanged(order, order.getStatus().name(), "SUCCESS");
            }
            return;
        }
        if (assignment.getPickedUpAt() == null) {
            throw new IllegalStateException("Confirm pickup from the seller before marking the order out for delivery.");
        }
        if (order.getStatus() != Order.OrderStatus.SHIPPED
                && order.getStatus() != Order.OrderStatus.OUT_FOR_DELIVERY) {
            throw new IllegalStateException("This order is not ready to go out for delivery.");
        }

        String otp = generateDeliveryOtp();
        sendDeliveryOtp(assignment, partner, otp);
        assignment.setDeliveryOtpHash(hashOtp(assignment.getId(), otp));
        assignment.setDeliveryOtpAttempts(0);
        assignment.setOutForDeliveryAt(OffsetDateTime.now());
        assignmentRepository.save(assignment);
        if (order.getStatus() != Order.OrderStatus.OUT_FOR_DELIVERY) {
            order.setStatus(Order.OrderStatus.OUT_FOR_DELIVERY);
            orderRepository.save(order);
            notificationService.orderStatusChanged(order, order.getStatus().name(), "SUCCESS");
        }
    }

    @Transactional(noRollbackFor = InvalidDeliveryOtpException.class)
    public void confirmDelivery(String email, Long assignmentId, String otp, MultipartFile deliveryPhoto) {
        Long userId = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"))
                .getId();
        CourierPartner partner = partnerRepository.findByUserId(userId)
                .filter(CourierPartner::isActive)
                .orElseThrow(() -> new IllegalStateException("Active courier partner account not found"));
        CourierAssignment assignment = assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new IllegalArgumentException("Courier assignment not found"));
        if (assignment.getCourierPartner() == null
                || !partner.getId().equals(assignment.getCourierPartner().getId())) {
            throw new IllegalArgumentException("This delivery is not assigned to your courier account.");
        }
        if (assignment.getOutForDeliveryAt() == null) {
            throw new IllegalStateException("Mark this order out for delivery before confirming delivery.");
        }
        if (assignment.getDeliveredAt() != null) {
            throw new IllegalStateException("This delivery has already been confirmed.");
        }
        Order order = assignment.getOrder();
        if (order.getStatus() != Order.OrderStatus.OUT_FOR_DELIVERY) {
            throw new IllegalStateException("This order is not currently out for delivery.");
        }
        if (deliveryPhoto == null || deliveryPhoto.isEmpty()) {
            throw new IllegalArgumentException(
                    "Take and upload a photo of the opened product before confirming delivery.");
        }
        if (assignment.getDeliveryOtpHash() == null) {
            throw new IllegalStateException(
                    "The delivery OTP is missing. Ask the customer to contact support.");
        }
        if (assignment.getDeliveryOtpAttempts() >= MAX_OTP_ATTEMPTS) {
            throw new IllegalStateException(
                    "Too many incorrect OTP attempts. Contact support to verify this delivery.");
        }
        assignment.setDeliveryOtpAttempts(assignment.getDeliveryOtpAttempts() + 1);
        if (!MessageDigest.isEqual(
                assignment.getDeliveryOtpHash().getBytes(StandardCharsets.US_ASCII),
                hashOtp(assignmentId, otp).getBytes(StandardCharsets.US_ASCII))) {
            assignmentRepository.save(assignment);
            throw new InvalidDeliveryOtpException(
                    "The customer delivery OTP is incorrect. Verify it with the customer and try again.");
        }

        try {
            assignment.setDeliveryPhotoUrl(imageStorage.save(deliveryPhoto));
        } catch (IOException exception) {
            throw new IllegalStateException(
                    "Could not save the product delivery photo. Delivery was not confirmed.", exception);
        }
        assignment.setDeliveredAt(java.time.OffsetDateTime.now());
        assignment.setDeliveryOtpHash(null);
        assignmentRepository.save(assignment);

        List<CourierAssignment> orderAssignments = assignmentRepository.findByOrderId(order.getId());
        boolean allDeliveriesConfirmed = !orderAssignments.isEmpty()
                && orderAssignments.stream().allMatch(item -> item.getDeliveredAt() != null);
        if (allDeliveriesConfirmed) {
            order.setStatus(Order.OrderStatus.DELIVERED);
            orderRepository.save(order);
            notificationService.orderStatusChanged(order, order.getStatus().name(), "SUCCESS");
            sendDeliveryConfirmation(order);
        }
    }

    private CourierDeliveryResponse toResponse(CourierAssignment assignment) {
        var order = assignment.getOrder();
        var seller = assignment.getSeller();
        var customer = order.getUser();
        var address = order.getShippingAddress();
        List<String> products = orderItemRepository.findByOrderIdOrderByIdAsc(order.getId())
                .stream()
                .filter(item -> assignment.getSeller().getId().equals(item.getSellerId()))
                .map(OrderItem::getProductName)
                .distinct()
                .toList();
        String customerName = String.join(" ",
                customer.getFirstName() == null ? "" : customer.getFirstName(),
                customer.getLastName() == null ? "" : customer.getLastName()).trim();
        String deliveryAddress = address == null ? "" : formatAddress(
                address.getAddressLine1(),
                address.getAddressLine2() == null ? "" : address.getAddressLine2(),
                address.getCity(),
                address.getState(),
                address.getPostalCode(),
                address.getCountry());
        String pickupAddress = formatAddress(
                seller.getAddressLine1(),
                seller.getAddressLine2() == null ? "" : seller.getAddressLine2(),
                seller.getCity(),
                seller.getState(),
                seller.getPostalCode(),
                seller.getCountry());
        var settlement = findDeliverySettlement(order.getId(), seller.getId());
        String sellerPayoutStatus = settlement.map(item -> item.getPayoutStatus())
                .orElse("NOT_STARTED");
        String courierPayoutStatus = settlement.map(item -> item.getCourierPayoutStatus())
                .orElse("NOT_STARTED");
        boolean pickupNotConfirmed = assignment.getPickedUpAt() == null
                && (order.getStatus() == Order.OrderStatus.READY_FOR_PICKUP
                        || order.getStatus() == Order.OrderStatus.SHIPPED
                        || order.getStatus() == Order.OrderStatus.OUT_FOR_DELIVERY);
        boolean adminPayoutSucceeded = "SUCCESS".equals(sellerPayoutStatus);
        boolean courierPaymentDue = assignment.getDeliveryPayoutAmount() != null
                && assignment.getDeliveryPayoutAmount().signum() > 0;
        boolean courierPaymentConfirmed = "PAID_DIRECTLY_BY_SELLER".equals(courierPayoutStatus);
        boolean canConfirmCourierPayment = pickupNotConfirmed && adminPayoutSucceeded
                && courierPaymentDue && !courierPaymentConfirmed;
        boolean canPickup = pickupNotConfirmed && adminPayoutSucceeded
                && (!courierPaymentDue || courierPaymentConfirmed);
        boolean canMarkOutForDelivery = assignment.getPickedUpAt() != null
                && assignment.getOutForDeliveryAt() == null
                && (order.getStatus() == Order.OrderStatus.SHIPPED
                        || order.getStatus() == Order.OrderStatus.OUT_FOR_DELIVERY);
        boolean canDeliver = assignment.getOutForDeliveryAt() != null
                && assignment.getDeliveredAt() == null
                && order.getStatus() == Order.OrderStatus.OUT_FOR_DELIVERY;
        return new CourierDeliveryResponse(
                assignment.getId(),
                order.getId(),
                order.getStatus().name(),
                seller.getShopName(),
                seller.getContactPerson(),
                seller.getBusinessEmail(),
                pickupAddress,
                seller.getPhone(),
                customerName,
                customer.getEmail(),
                deliveryAddress,
                address == null ? null : address.getPhone(),
                products,
                assignment.getAssignedAt(),
                assignment.getDeliveryPayoutAmount(),
                sellerPayoutStatus,
                courierPayoutStatus,
                canConfirmCourierPayment,
                courierPaymentConfirmed,
                canPickup,
                assignment.getPickedUpAt() != null,
                assignment.getPickedUpAt(),
                canMarkOutForDelivery,
                assignment.getOutForDeliveryAt(),
                canDeliver,
                assignment.getDeliveredAt() != null,
                assignment.getDeliveredAt(),
                assignment.getDeliveryPhotoUrl());
    }

    private String formatAddress(String... parts) {
        return java.util.Arrays.stream(parts)
                .filter(part -> part != null && !part.isBlank())
                .collect(java.util.stream.Collectors.joining(", "));
    }

    private java.util.Optional<com.veltrizkart.seller.entity.Settlement> findDeliverySettlement(
            Long orderId, Long sellerId) {
        List<com.veltrizkart.seller.entity.Settlement> settlements =
                settlementRepository.findByOrderIdAndSellerIdOrderByCreatedAtDescIdDesc(orderId, sellerId);
        return settlements.stream()
                .filter(item -> "SUCCESS".equals(item.getPayoutStatus())
                        && "PAID_DIRECTLY_BY_SELLER".equals(item.getCourierPayoutStatus()))
                .findFirst()
                .or(() -> settlements.stream()
                        .filter(item -> "SUCCESS".equals(item.getPayoutStatus()))
                        .findFirst())
                .or(() -> settlements.stream().findFirst());
    }

    private String generateDeliveryOtp() {
        return "%06d".formatted(SECURE_RANDOM.nextInt(1_000_000));
    }

    private String hashOtp(Long assignmentId, String otp) {
        if (otp == null || !otp.matches("\\d{6}")) {
            return "";
        }
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest((assignmentId + ":" + otp).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("Could not validate delivery OTP.", exception);
        }
    }

    private void sendDeliveryOtp(CourierAssignment assignment, CourierPartner partner, String otp) {
        SimpleMailMessage message = new SimpleMailMessage();
        if (mailFrom != null && !mailFrom.isBlank()) {
            message.setFrom(mailFrom);
        }
        message.setTo(assignment.getOrder().getUser().getEmail());
        message.setSubject("VeltrizKart delivery OTP for order #" + assignment.getOrder().getId());
        message.setText("""
                Your VeltrizKart order #%d is out for delivery.

                Share this one-time password with your courier only when the product has reached you:
                %s

                Do not share this OTP before you receive the delivery.

                Courier partner: %s
                Contact person: %s
                Phone: %s
                """.formatted(
                assignment.getOrder().getId(),
                otp,
                partner.getBusinessName(),
                partner.getContactName(),
                partner.getPhone()));
        try {
            mailSender.send(message);
        } catch (MailException exception) {
            throw new IllegalStateException(
                    "Could not email the customer delivery OTP. The order was not marked out for delivery.",
                    exception);
        }
    }

    private void sendDeliveryConfirmation(Order order) {
        if (mailFrom == null || mailFrom.isBlank()) {
            logger.warn("Product delivery email not sent for order {}: SMTP_FROM is not configured.",
                    order.getId());
            return;
        }

        User customer = order.getUser();
        String customerName = customer.getFirstName();
        if (customerName == null || customerName.isBlank()) {
            customerName = "Customer";
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(mailFrom);
        message.setTo(customer.getEmail());
        message.setSubject("Your product has been delivered - VeltrizKart order #" + order.getId());
        message.setText("""
                Hello %s,

                Your VeltrizKart order #%d has been successfully delivered.

                If the product is missing, damaged, or not as expected, please contact VeltrizKart support from your account.

                Thank you for shopping with VeltrizKart.
                """.formatted(customerName, order.getId()));
        try {
            mailSender.send(message);
        } catch (MailException exception) {
            logger.warn("Product delivery email failed for order {} and customer {}",
                    order.getId(), customer.getEmail(), exception);
        }
    }

    public static class InvalidDeliveryOtpException extends IllegalArgumentException {
        public InvalidDeliveryOtpException(String message) {
            super(message);
        }
    }
}
