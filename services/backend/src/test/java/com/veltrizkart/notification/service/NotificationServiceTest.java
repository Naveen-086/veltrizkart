package com.veltrizkart.notification.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.veltrizkart.notification.dto.NotificationResponse;
import com.veltrizkart.notification.entity.Notification;
import com.veltrizkart.notification.repository.NotificationRepository;
import com.veltrizkart.order.entity.Order;
import com.veltrizkart.order.entity.OrderItem;
import com.veltrizkart.order.repository.OrderItemRepository;
import com.veltrizkart.seller.entity.Seller;
import com.veltrizkart.seller.repository.SellerRepository;
import com.veltrizkart.user.entity.User;
import com.veltrizkart.user.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private OrderItemRepository orderItemRepository;
    @Mock
    private SellerRepository sellerRepository;

    private NotificationService service;

    @BeforeEach
    void setUp() {
        service = new NotificationService(
                notificationRepository, userRepository, orderItemRepository, sellerRepository);
    }

    @Test
    void newOrderNotifiesCustomerSellerAndAdminsWithPaymentSummary() {
        User customer = user(1L);
        User sellerUser = user(2L);
        User admin = user(3L);
        Seller seller = new Seller();
        seller.setUser(sellerUser);
        Order order = new Order();
        ReflectionTestUtils.setField(order, "id", 42L);
        order.setUser(customer);
        order.setTotalAmount(new BigDecimal("150.00"));
        OrderItem item = new OrderItem();
        item.setSellerId(9L);
        when(orderItemRepository.findByOrderIdOrderByIdAsc(42L)).thenReturn(List.of(item));
        when(sellerRepository.findById(9L)).thenReturn(Optional.of(seller));
        when(userRepository.findEnabledUsersByRoleNames(Set.of("ADMIN", "SUPER_ADMIN")))
                .thenReturn(List.of(admin));

        service.orderPlaced(order);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository, times(3)).save(captor.capture());
        verify(notificationRepository, times(3)).deleteOlderThanLatest10ByUserId(any());
        List<Notification> saved = captor.getAllValues();
        assertEquals(Set.of(customer, sellerUser, admin),
                saved.stream().map(Notification::getUser).collect(java.util.stream.Collectors.toSet()));
        assertEquals(Set.of("PENDING"),
                saved.stream().map(Notification::getMessage)
                        .map(message -> message.substring(message.indexOf("payment status: ") + 16,
                                message.indexOf('.', message.indexOf("payment status: "))))
                        .collect(java.util.stream.Collectors.toSet()));
        assertEquals(Set.of("₹150.00"), saved.stream()
                .map(Notification::getMessage)
                .map(message -> message.substring(message.indexOf("Total ") + 6, message.indexOf(';')))
                .collect(java.util.stream.Collectors.toSet()));
    }

    @Test
    void inboxTrimsOldNotificationsBeforeReturningLatestTen() {
        User customer = user(1L);
        Notification latest = new Notification();
        latest.setUser(customer);
        latest.setType("ORDER_PLACED");
        latest.setTitle("Order placed");
        latest.setMessage("Your order was placed.");
        when(userRepository.findByEmail("customer@example.com")).thenReturn(Optional.of(customer));
        when(notificationRepository.findTop10ByUserIdOrderByCreatedAtDescIdDesc(1L))
                .thenReturn(List.of(latest));

        List<NotificationResponse> response = service.getMine("customer@example.com");

        assertEquals(1, response.size());
        verify(notificationRepository).deleteOlderThanLatest10ByUserId(eq(1L));
        verify(notificationRepository).findTop10ByUserIdOrderByCreatedAtDescIdDesc(1L);
    }

    private User user(Long id) {
        User user = new User();
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }
}
