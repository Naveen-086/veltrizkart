package com.veltrizkart.courier.service;

import java.util.List;
import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import com.veltrizkart.courier.entity.CourierPartner;
import com.veltrizkart.courier.repository.CourierAssignmentRepository;
import com.veltrizkart.courier.repository.CourierPartnerRepository;
import com.veltrizkart.notification.service.NotificationService;
import com.veltrizkart.order.entity.Order;
import com.veltrizkart.order.repository.OrderItemRepository;
import com.veltrizkart.order.repository.OrderRepository;
import com.veltrizkart.seller.entity.Seller;
import com.veltrizkart.seller.repository.SellerRepository;

@Service
public class CourierDispatchService {
    private static final Logger logger = LoggerFactory.getLogger(CourierDispatchService.class);

    private final CourierAssignmentRepository assignmentRepository;
    private final CourierPartnerRepository partnerRepository;
    private final OrderItemRepository orderItemRepository;
    private final OrderRepository orderRepository;
    private final SellerRepository sellerRepository;
    private final NotificationService notificationService;
    private final JavaMailSender mailSender;
    private final String mailFrom;

    public CourierDispatchService(
            CourierAssignmentRepository assignmentRepository,
            CourierPartnerRepository partnerRepository,
            OrderItemRepository orderItemRepository,
            OrderRepository orderRepository,
            SellerRepository sellerRepository,
            NotificationService notificationService,
            JavaMailSender mailSender,
            @Value("${app.mail.from:}") String mailFrom) {
        this.assignmentRepository = assignmentRepository;
        this.partnerRepository = partnerRepository;
        this.orderItemRepository = orderItemRepository;
        this.orderRepository = orderRepository;
        this.sellerRepository = sellerRepository;
        this.notificationService = notificationService;
        this.mailSender = mailSender;
        this.mailFrom = mailFrom;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void dispatchSellerOrder(Long orderId, Long sellerId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));
        Seller seller = sellerRepository.findById(sellerId)
                .orElseThrow(() -> new IllegalArgumentException("Seller not found: " + sellerId));
        var existingAssignment = assignmentRepository.findByOrderIdAndSellerId(orderId, sellerId);
        if (existingAssignment.isPresent()) {
            var assignment = existingAssignment.get();
            CourierPartner assignedPartner = assignment.getCourierPartner();
            if (assignedPartner != null && isPartnerInSellerCity(assignedPartner, seller)) {
                return;
            }
            if (assignment.getPickedUpAt() != null) {
                logger.error("Courier assignment {} for order {} is outside seller {}'s service city, "
                                + "but pickup is already confirmed.",
                        assignment.getId(), orderId, sellerId);
                return;
            }

            CourierPartner localPartner = findNearestPartner(order, seller);
            if (localPartner == null) {
                assignment.setCourierPartner(null);
                assignmentRepository.save(assignment);
                logger.warn("Cleared the out-of-area courier for order {} because no available courier serves "
                                + "seller city {}, {}.",
                        orderId, seller.getCity(), seller.getState());
                return;
            }
            assignment.setCourierPartner(localPartner);
            assignmentRepository.save(assignment);
            logger.info("Reassigned order {} to courier {} serving seller city {}, {}.",
                    orderId, localPartner.getId(), seller.getCity(), seller.getState());
            return;
        }
        assignNearestPartner(order, seller);
    }

    @Transactional
    public void notifySellerReadyForPickup(Long orderId, Long sellerId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));
        Seller seller = sellerRepository.findById(sellerId)
                .orElseThrow(() -> new IllegalArgumentException("Seller not found: " + sellerId));
        dispatchSellerOrder(orderId, sellerId);
        var assignment = assignmentRepository.findByOrderIdAndSellerId(orderId, sellerId);
        if (assignment.isEmpty() || assignment.get().getCourierPartner() == null) {
            logger.warn("Cannot notify a courier that order {} is ready: no courier assignment for seller {}",
                    orderId, sellerId);
            return;
        }

        var partner = assignment.get().getCourierPartner();
        if (!isPartnerInSellerCity(partner, seller)) {
            logger.warn("Cannot notify courier {} for order {} because it does not serve seller city {}, {}.",
                    partner.getId(), orderId, seller.getCity(), seller.getState());
            return;
        }
        notificationService.courierReadyForPickup(partner, order, seller);
        sendReadyForPickupEmail(partner, order, seller);
    }

    private void assignNearestPartner(Order order, Seller seller) {
        CourierPartner nearest = findNearestPartner(order, seller);
        if (nearest == null) {
            assignmentRepository.insertIfAbsent(order.getId(), seller.getId(), null);
            logger.warn("No available approved courier partner serves seller city {}, {} for order {}",
                    seller.getCity(), seller.getState(), order.getId());
            return;
        }

        assignmentRepository.insertIfAbsent(order.getId(), seller.getId(), nearest.getId());
    }

    private CourierPartner findNearestPartner(Order order, Seller seller) {
        if (!StringUtils.hasText(seller.getCity()) || !StringUtils.hasText(seller.getState())) {
            logger.warn("Cannot assign courier for order {}: seller {} has no city or state configured.",
                    order.getId(), seller.getId());
            return null;
        }
        CourierPartner nearest = partnerRepository.findByActiveTrueAndAvailableTrue().stream()
                .filter(this::isEligibleCourier)
                .filter(partner -> isPartnerInSellerCity(partner, seller))
                .min((first, second) -> Long.compare(first.getId(), second.getId()))
                .orElse(null);
        return nearest;
    }

    private boolean isPartnerInSellerCity(CourierPartner partner, Seller seller) {
        if (!isEligibleCourier(partner)) {
            return false;
        }
        if (!StringUtils.hasText(seller.getCity()) || !StringUtils.hasText(seller.getState())) {
            return false;
        }
        String serviceCity = partner.getServiceCity();
        String serviceState = partner.getServiceState();
        if (!StringUtils.hasText(serviceCity) || !StringUtils.hasText(serviceState)) {
            return false;
        }
        return normalizeLocation(serviceCity).equals(normalizeLocation(seller.getCity()))
                && normalizeLocation(serviceState).equals(normalizeLocation(seller.getState()));
    }

    private static String normalizeLocation(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replaceAll("[^\\p{Alnum}]+", " ")
                .trim()
                .replaceAll("\\s+", " ")
                .toLowerCase(Locale.ROOT);
    }

    private boolean isEligibleCourier(CourierPartner partner) {
        if (partner == null || !partner.isActive() || !partner.isAvailable() || partner.getUser() == null) {
            return false;
        }
        var courierUser = partner.getUser();
        return courierUser.isEnabled()
                && courierUser.isEmailVerified()
                && courierUser.getRoles().stream().anyMatch(role -> "COURIER_PARTNER".equals(role.getName()));
    }

    private void sendReadyForPickupEmail(CourierPartner partner, Order order, Seller seller) {
        if (!StringUtils.hasText(mailFrom)) {
            logger.warn("Courier ready-for-pickup email not sent for order {}: SMTP_FROM is not configured.",
                    order.getId());
            return;
        }
        try {
            List<String> products = orderItemRepository.findByOrderIdOrderByIdAsc(order.getId())
                    .stream()
                    .filter(item -> seller.getId().equals(item.getSellerId()))
                    .map(item -> item.getProductName() + " x " + item.getQuantity())
                    .toList();
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(mailFrom);
            message.setTo(partner.getUser().getEmail());
            message.setSubject("Pickup ready - VeltrizKart order #" + order.getId());
            message.setText("Hello " + partner.getContactName() + ",\n\n"
                    + "The seller has packed this order and it is ready for pickup.\n"
                    + "Order: #" + order.getId() + "\n"
                    + "Pickup: " + seller.getShopName() + ", " + seller.getAddressLine1() + ", "
                    + seller.getCity() + ", " + seller.getState() + " " + seller.getPostalCode() + "\n"
                    + "Seller contact: " + seller.getContactPerson() + ", " + seller.getPhone()
                    + ", " + seller.getBusinessEmail() + "\n"
                    + "Delivery: " + order.getShippingAddress().getFullName() + ", "
                    + order.getShippingAddress().getAddressLine1()
                    + (StringUtils.hasText(order.getShippingAddress().getAddressLine2())
                            ? ", " + order.getShippingAddress().getAddressLine2() : "")
                    + ", " + order.getShippingAddress().getCity() + ", "
                    + order.getShippingAddress().getState() + " "
                    + order.getShippingAddress().getPostalCode() + ", "
                    + order.getShippingAddress().getCountry() + "\n"
                    + "Customer phone: " + order.getShippingAddress().getPhone() + "\n"
                    + "Customer email: " + order.getUser().getEmail() + "\n\n"
                    + "Items:\n" + (products.isEmpty()
                            ? "See courier dashboard for item details."
                            : String.join("\n", products)) + "\n\n"
                    + "Delivery fee paid directly by the seller at pickup: ₹"
                    + amount(seller, order.getId()) + "\n"
                    + "The seller pays this fee only after the admin payout reaches the seller. "
                    + "Collect the fee before confirming pickup in your dashboard.\n\n"
                    + "Sign in to your VeltrizKart courier account to confirm pickup.");
            mailSender.send(message);
        } catch (MailException exception) {
            logger.warn("Courier ready-for-pickup email failed for partner {} and order {}",
                    partner.getId(), order.getId(), exception);
        }
    }

    private String amount(Seller seller, Long orderId) {
        return assignmentRepository.findByOrderIdAndSellerId(orderId, seller.getId())
                .map(assignment -> assignment.getDeliveryPayoutAmount() == null
                        ? "0.00"
                        : assignment.getDeliveryPayoutAmount().setScale(2, java.math.RoundingMode.HALF_UP)
                                .toPlainString())
                .orElse(BigDecimal.ZERO.setScale(2).toPlainString());
    }

}
