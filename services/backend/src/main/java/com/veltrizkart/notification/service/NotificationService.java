package com.veltrizkart.notification.service;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.veltrizkart.notification.dto.NotificationResponse;
import com.veltrizkart.notification.entity.Notification;
import com.veltrizkart.notification.repository.NotificationRepository;
import com.veltrizkart.order.entity.Order;
import com.veltrizkart.order.entity.OrderItem;
import com.veltrizkart.order.repository.OrderItemRepository;
import com.veltrizkart.payment.entity.Payment;
import com.veltrizkart.product.entity.Product;
import com.veltrizkart.product.image.entity.ProductImage;
import com.veltrizkart.seller.entity.Seller;
import com.veltrizkart.seller.repository.SellerRepository;
import com.veltrizkart.seller.entity.Settlement;
import com.veltrizkart.user.entity.User;
import com.veltrizkart.user.repository.UserRepository;

@Service
public class NotificationService {

    private static final Set<String> ADMIN_ROLES = Set.of("ADMIN", "SUPER_ADMIN");

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final OrderItemRepository orderItemRepository;
    private final SellerRepository sellerRepository;

    public NotificationService(
            NotificationRepository notificationRepository,
            UserRepository userRepository,
            OrderItemRepository orderItemRepository,
            SellerRepository sellerRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.orderItemRepository = orderItemRepository;
        this.sellerRepository = sellerRepository;
    }

    @Transactional
    public List<NotificationResponse> getMine(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        notificationRepository.deleteOlderThanLatest10ByUserId(user.getId());
        return notificationRepository.findTop10ByUserIdOrderByCreatedAtDescIdDesc(user.getId())
                .stream().map(NotificationResponse::from).toList();
    }

    @Transactional
    public long getUnreadCount(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        notificationRepository.deleteOlderThanLatest10ByUserId(user.getId());
        return notificationRepository.countByUserIdAndReadAtIsNull(user.getId());
    }

    @Transactional
    public NotificationResponse markRead(String email, Long notificationId) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        Notification notification = notificationRepository.findByIdAndUserId(notificationId, user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Notification not found"));
        if (notification.getReadAt() == null) {
            notification.setReadAt(OffsetDateTime.now());
        }
        return NotificationResponse.from(notification);
    }

    @Transactional
    public void markAllRead(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        notificationRepository.markAllRead(user.getId(), OffsetDateTime.now());
    }

    @Transactional
    public void orderPlaced(Order order) {
        String paymentDetails = "Total " + money(order.getTotalAmount()) + "; payment status: PENDING.";
        add(order.getUser(), "ORDER_PLACED", "Order placed",
                "Order #" + order.getId() + " was placed. " + paymentDetails, "ORDER", order.getId());
        notifyOrderSellers(order, "NEW_ORDER", "New order received",
                "Order #" + order.getId() + " contains your products. " + paymentDetails);
        notifyAdmins("NEW_ORDER", "New customer order",
                "Order #" + order.getId() + " was placed. " + paymentDetails, "ORDER", order.getId());
    }

    @Transactional
    public void orderStatusChanged(Order order, String status, String paymentStatus) {
        String displayStatus = switch (status) {
            case "SHIPPED" -> "Picked for delivery";
            case "OUT_FOR_DELIVERY" -> "Out for delivery";
            case "DELIVERED" -> "Delivered to address";
            case "READY_FOR_PICKUP" -> "Ready for pickup";
            default -> status.replace('_', ' ');
        };
        String message = "Order #" + order.getId() + " status is now " + displayStatus
                + ". Payment status: " + paymentStatus + "; order total: " + money(order.getTotalAmount()) + ".";
        add(order.getUser(), "ORDER_STATUS", "Order status updated", message, "ORDER", order.getId());
        notifyOrderSellers(order, "ORDER_STATUS", "Order status updated", message);
        notifyAdmins("ORDER_STATUS", "Order status updated", message, "ORDER", order.getId());
    }

    @Transactional
    public void orderCancelled(Order order, String paymentStatus, String refundStatus, BigDecimal refundAmount) {
        String message = "Order #" + order.getId() + " was cancelled. Payment status: " + paymentStatus
                + "; refund status: " + refundStatus + "; refund amount: " + money(refundAmount) + ".";
        add(order.getUser(), "ORDER_CANCELLED", "Order cancelled", message, "ORDER", order.getId());
        notifyOrderSellers(order, "ORDER_CANCELLED", "Order cancelled", message);
        notifyAdmins("ORDER_CANCELLED", "Order cancelled", message, "ORDER", order.getId());
    }

    @Transactional
    public void paymentChanged(Payment payment) {
        Order order = payment.getOrder();
        String message = "Order #" + order.getId() + ": payment " + payment.getStatus()
                + " for " + money(payment.getAmount()) + "; order status: " + order.getStatus() + ".";
        add(order.getUser(), "PAYMENT_STATUS", "Payment " + payment.getStatus().name().toLowerCase(),
                message, "ORDER", order.getId());
        notifyOrderSellers(order, "PAYMENT_STATUS", "Payment information updated", message);
        notifyAdmins("PAYMENT_STATUS", "Payment information updated", message, "ORDER", order.getId());
    }

    @Transactional
    public void refundChanged(Payment payment) {
        Order order = payment.getOrder();
        BigDecimal refundAmount = payment.getRefundAmount() == null ? BigDecimal.ZERO : payment.getRefundAmount();
        String message = "Order #" + order.getId() + ": refund status " + payment.getRefundStatus()
                + " for " + money(refundAmount) + ". Payment status: " + payment.getStatus() + ".";
        add(order.getUser(), "REFUND_STATUS", "Refund " + payment.getRefundStatus().name().toLowerCase(),
                message, "ORDER", order.getId());
        notifyOrderSellers(order, "REFUND_STATUS", "Order refund updated", message);
        notifyAdmins("REFUND_STATUS", "Order refund updated", message, "ORDER", order.getId());
    }

    @Transactional
    public void productSubmitted(Product product) {
        String message = "Seller " + product.getSeller().getShopName()
                + " submitted product \"" + product.getName() + "\" for review.";
        notifyAdmins("PRODUCT_REVIEW", "New product submitted for review",
                message, "PRODUCT", product.getId());
    }

    @Transactional
    public void productReviewed(Product product, boolean approved, String reason) {
        String status = approved ? "approved" : "rejected";
        String message = "Your product \"" + product.getName() + "\" was " + status + "."
                + (reason == null || reason.isBlank() ? "" : " Reason: " + reason);
        add(product.getSeller().getUser(), "PRODUCT_REVIEW", "Product " + status,
                message, "PRODUCT", product.getId());
    }

    @Transactional
    public void imageSubmitted(ProductImage image) {
        Product product = image.getProduct();
        notifyAdmins("IMAGE_REVIEW", "New product image submitted for review",
                "Seller " + product.getSeller().getShopName() + " added an image to \""
                        + product.getName() + "\" for review.",
                "IMAGE", image.getId());
    }

    @Transactional
    public void imageReviewed(ProductImage image, boolean approved, String reason) {
        Product product = image.getProduct();
        String status = approved ? "approved" : "rejected";
        String message = "An image for \"" + product.getName() + "\" was " + status + "."
                + (reason == null || reason.isBlank() ? "" : " Reason: " + reason);
        add(product.getSeller().getUser(), "IMAGE_REVIEW", "Product image " + status,
                message, "IMAGE", image.getId());
    }

    @Transactional
    public void settlementChanged(Settlement settlement) {
        String message = "Seller payout " + settlement.getPayoutStatus() + " for "
                + money(settlement.getNetAmount()) + ". Transfer reference: " + settlement.getTransferId() + ".";
        Seller seller = settlement.getSeller();
        add(seller.getUser(), "SETTLEMENT_STATUS", "Seller payout " + settlement.getPayoutStatus().toLowerCase(),
                message, "SETTLEMENT", settlement.getId());
        notifyAdmins("SETTLEMENT_STATUS", "Seller payout " + settlement.getPayoutStatus().toLowerCase(),
                message, "SETTLEMENT", settlement.getId());
    }

    private void notifyOrderSellers(Order order, String type, String title, String message) {
        Map<Long, User> recipients = new LinkedHashMap<>();
        for (OrderItem item : orderItemRepository.findByOrderIdOrderByIdAsc(order.getId())) {
            if (item.getSellerId() != null) {
                sellerRepository.findById(item.getSellerId()).ifPresent(seller ->
                        recipients.put(seller.getUser().getId(), seller.getUser()));
            }
        }
        recipients.values().forEach(user -> add(user, type, title, message, "ORDER", order.getId()));
    }

    private void notifyAdmins(String type, String title, String message, String relatedType, Long relatedId) {
        userRepository.findEnabledUsersByRoleNames(ADMIN_ROLES)
                .forEach(user -> add(user, type, title, message, relatedType, relatedId));
    }

    public void courierAssigned(
            com.veltrizkart.courier.entity.CourierPartner partner,
            com.veltrizkart.order.entity.Order order,
            com.veltrizkart.seller.entity.Seller seller) {
        add(partner.getUser(), "COURIER_ASSIGNED", "New delivery assigned",
                "Order #" + order.getId() + " has been assigned to you for pickup from "
                        + seller.getShopName() + ".",
                "ORDER", order.getId());
    }

    public void courierReadyForPickup(
            com.veltrizkart.courier.entity.CourierPartner partner,
            com.veltrizkart.order.entity.Order order,
            com.veltrizkart.seller.entity.Seller seller) {
        add(partner.getUser(), "COURIER_PICKUP_READY", "Pickup ready",
                "Order #" + order.getId() + " is ready for pickup from "
                        + seller.getShopName() + ".",
                "ORDER", order.getId());
    }

    private void add(User user, String type, String title, String message, String relatedType, Long relatedId) {
        Notification notification = new Notification();
        notification.setUser(user);
        notification.setType(type);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setRelatedType(relatedType);
        notification.setRelatedId(relatedId == null ? null : relatedId.toString());
        notificationRepository.save(notification);
        notificationRepository.deleteOlderThanLatest10ByUserId(user.getId());
    }

    private String money(BigDecimal amount) {
        return "₹" + (amount == null ? "0.00" : amount.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString());
    }
}
