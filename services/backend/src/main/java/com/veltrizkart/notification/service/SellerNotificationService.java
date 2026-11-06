package com.veltrizkart.notification.service;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.veltrizkart.notification.dto.SellerNotificationResponse;
import com.veltrizkart.notification.entity.SellerNotification;
import com.veltrizkart.notification.repository.SellerNotificationRepository;
import com.veltrizkart.order.entity.Order;
import com.veltrizkart.order.entity.OrderItem;
import com.veltrizkart.order.repository.OrderItemRepository;
import com.veltrizkart.seller.entity.Seller;
import com.veltrizkart.seller.repository.SellerRepository;
import com.veltrizkart.user.entity.User;
import com.veltrizkart.user.repository.UserRepository;

@Service
public class SellerNotificationService {
    private static final String ORDER_CANCELLED = "ORDER_CANCELLED";

    private final SellerNotificationRepository notificationRepository;
    private final SellerRepository sellerRepository;
    private final OrderItemRepository orderItemRepository;
    private final UserRepository userRepository;
    private final ApplicationEventPublisher eventPublisher;

    public SellerNotificationService(
            SellerNotificationRepository notificationRepository,
            SellerRepository sellerRepository,
            OrderItemRepository orderItemRepository,
            UserRepository userRepository,
            ApplicationEventPublisher eventPublisher) {
        this.notificationRepository = notificationRepository;
        this.sellerRepository = sellerRepository;
        this.orderItemRepository = orderItemRepository;
        this.userRepository = userRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public void notifyOrderCancelled(Order order) {
        Map<Long, Seller> affectedSellers = new LinkedHashMap<>();
        for (OrderItem item : orderItemRepository.findByOrderIdOrderByIdAsc(order.getId())) {
            if (item.getSellerId() != null) {
                sellerRepository.findById(item.getSellerId())
                        .ifPresent(seller -> affectedSellers.putIfAbsent(seller.getId(), seller));
            }
        }

        List<Long> notificationIds = affectedSellers.values().stream()
                .map(seller -> notificationRepository.findBySellerIdAndOrderIdAndNotificationType(
                                seller.getId(), order.getId(), ORDER_CANCELLED)
                        .orElseGet(() -> createCancellationNotification(seller, order)))
                .map(SellerNotification::getId)
                .toList();

        if (!notificationIds.isEmpty()) {
            eventPublisher.publishEvent(new SellerCancellationNotificationsCreated(notificationIds));
        }
    }

    @Transactional(readOnly = true)
    public List<SellerNotificationResponse> getMine(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        Seller seller = sellerRepository.findByUserId(user.getId())
                .orElseThrow(() -> new IllegalStateException("Seller account not found"));
        return notificationRepository.findBySellerIdOrderByCreatedAtDesc(seller.getId()).stream()
                .map(SellerNotificationResponse::from)
                .toList();
    }

    @Transactional
    public SellerNotificationResponse markRead(String email, Long notificationId) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        Seller seller = sellerRepository.findByUserId(user.getId())
                .orElseThrow(() -> new IllegalStateException("Seller account not found"));
        SellerNotification notification = notificationRepository.findById(notificationId)
                .filter(candidate -> candidate.getSeller().getId().equals(seller.getId()))
                .orElseThrow(() -> new IllegalArgumentException("Notification not found"));
        if (notification.getReadAt() == null) {
            notification.setReadAt(OffsetDateTime.now());
        }
        return SellerNotificationResponse.from(notification);
    }

    private SellerNotification createCancellationNotification(Seller seller, Order order) {
        SellerNotification notification = new SellerNotification();
        notification.setSeller(seller);
        notification.setOrder(order);
        notification.setNotificationType(ORDER_CANCELLED);
        notification.setTitle("Order cancelled");
        notification.setMessage("Order #" + order.getId() + " containing your products was cancelled by the customer.");
        return notificationRepository.save(notification);
    }

    public record SellerCancellationNotificationsCreated(List<Long> notificationIds) { }
}
