package com.veltrizkart.courier.service;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.List;
import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import com.veltrizkart.courier.entity.CourierAssignment;
import com.veltrizkart.courier.entity.CourierPartner;
import com.veltrizkart.courier.repository.CourierAssignmentRepository;
import com.veltrizkart.courier.repository.CourierPartnerRepository;
import com.veltrizkart.customer.entity.Address;
import com.veltrizkart.notification.service.NotificationService;
import com.veltrizkart.order.entity.Order;
import com.veltrizkart.order.repository.OrderItemRepository;
import com.veltrizkart.order.repository.OrderRepository;
import com.veltrizkart.seller.entity.Seller;
import com.veltrizkart.seller.repository.SellerRepository;
import com.veltrizkart.user.entity.Role;
import com.veltrizkart.user.entity.User;

import org.mockito.ArgumentCaptor;

class CourierDispatchServiceTest {

    @Test
    void dispatchUsesExplicitCourierServiceCityWithoutAddressLookup() {
        CourierAssignmentRepository assignmentRepository = mock(CourierAssignmentRepository.class);
        CourierPartnerRepository partnerRepository = mock(CourierPartnerRepository.class);
        OrderItemRepository orderItemRepository = mock(OrderItemRepository.class);
        OrderRepository orderRepository = mock(OrderRepository.class);
        SellerRepository sellerRepository = mock(SellerRepository.class);
        NotificationService notificationService = mock(NotificationService.class);
        JavaMailSender mailSender = mock(JavaMailSender.class);

        Order order = mock(Order.class);
        when(order.getId()).thenReturn(42L);
        Seller seller = mock(Seller.class);
        when(seller.getId()).thenReturn(9L);
        when(seller.getAddressLine1()).thenReturn("Unknown address");
        when(seller.getCity()).thenReturn("Chennai");
        when(seller.getState()).thenReturn("Tamil Nadu");
        when(seller.getPostalCode()).thenReturn("600002");
        when(seller.getCountry()).thenReturn("India");
        when(orderRepository.findById(42L)).thenReturn(Optional.of(order));
        when(sellerRepository.findById(9L)).thenReturn(Optional.of(seller));
        when(assignmentRepository.findByOrderIdAndSellerId(42L, 9L)).thenReturn(Optional.empty());
        CourierPartner partner = mock(CourierPartner.class);
        configureEligiblePartner(partner, true);
        when(partner.getId()).thenReturn(7L);
        when(partner.getServiceCity()).thenReturn("Chennai");
        when(partner.getServiceState()).thenReturn("Tamil Nadu");
        when(partnerRepository.findByActiveTrueAndAvailableTrue()).thenReturn(List.of(partner));
        when(assignmentRepository.insertIfAbsent(42L, 9L, 7L)).thenReturn(1);

        CourierDispatchService service = new CourierDispatchService(
                assignmentRepository, partnerRepository, orderItemRepository, orderRepository,
                sellerRepository, notificationService, mailSender, "");

        service.dispatchSellerOrder(42L, 9L);

        verify(assignmentRepository).insertIfAbsent(42L, 9L, 7L);
    }

    @Test
    void createsPendingAssignmentInsteadOfAssigningCourierFromAnotherCity() {
        CourierAssignmentRepository assignmentRepository = mock(CourierAssignmentRepository.class);
        CourierPartnerRepository partnerRepository = mock(CourierPartnerRepository.class);
        OrderRepository orderRepository = mock(OrderRepository.class);
        SellerRepository sellerRepository = mock(SellerRepository.class);

        Order order = mock(Order.class);
        when(order.getId()).thenReturn(42L);
        Seller seller = mock(Seller.class);
        when(seller.getId()).thenReturn(9L);
        when(seller.getAddressLine1()).thenReturn("Main street");
        when(seller.getCity()).thenReturn("Jayankondam");
        when(seller.getState()).thenReturn("Tamil Nadu");
        when(seller.getPostalCode()).thenReturn("621802");
        when(seller.getCountry()).thenReturn("India");
        when(orderRepository.findById(42L)).thenReturn(Optional.of(order));
        when(sellerRepository.findById(9L)).thenReturn(Optional.of(seller));
        when(assignmentRepository.findByOrderIdAndSellerId(42L, 9L)).thenReturn(Optional.empty());
        CourierPartner chennaiPartner = mock(CourierPartner.class);
        configureEligiblePartner(chennaiPartner, true);
        when(chennaiPartner.getServiceCity()).thenReturn("Chennai");
        when(chennaiPartner.getServiceState()).thenReturn("Tamil Nadu");
        when(partnerRepository.findByActiveTrueAndAvailableTrue()).thenReturn(List.of(chennaiPartner));

        CourierDispatchService service = new CourierDispatchService(
                assignmentRepository,
                partnerRepository,
                mock(OrderItemRepository.class),
                orderRepository,
                sellerRepository,
                mock(NotificationService.class),
                mock(JavaMailSender.class),
                "");

        service.dispatchSellerOrder(42L, 9L);

        verify(assignmentRepository).insertIfAbsent(42L, 9L, null);
    }

    @Test
    void replacesExistingPrePickupAssignmentOutsideSellerCity() {
        CourierAssignmentRepository assignmentRepository = mock(CourierAssignmentRepository.class);
        CourierPartnerRepository partnerRepository = mock(CourierPartnerRepository.class);
        OrderRepository orderRepository = mock(OrderRepository.class);
        SellerRepository sellerRepository = mock(SellerRepository.class);

        Order order = mock(Order.class);
        when(order.getId()).thenReturn(42L);
        Seller seller = mock(Seller.class);
        when(seller.getId()).thenReturn(9L);
        when(seller.getAddressLine1()).thenReturn("Main street");
        when(seller.getCity()).thenReturn("Jayankondam");
        when(seller.getState()).thenReturn("Tamil Nadu");
        when(seller.getPostalCode()).thenReturn("621802");
        when(seller.getCountry()).thenReturn("India");
        when(orderRepository.findById(42L)).thenReturn(Optional.of(order));
        when(sellerRepository.findById(9L)).thenReturn(Optional.of(seller));

        CourierPartner oldPartner = mock(CourierPartner.class);
        configureEligiblePartner(oldPartner, true);
        when(oldPartner.getServiceCity()).thenReturn("Chennai");
        when(oldPartner.getServiceState()).thenReturn("Tamil Nadu");
        CourierAssignment oldAssignment = mock(CourierAssignment.class);
        when(oldAssignment.getCourierPartner()).thenReturn(oldPartner);
        when(assignmentRepository.findByOrderIdAndSellerId(42L, 9L)).thenReturn(Optional.of(oldAssignment));

        CourierPartner localPartner = mock(CourierPartner.class);
        configureEligiblePartner(localPartner, true);
        when(localPartner.getId()).thenReturn(12L);
        when(localPartner.getServiceCity()).thenReturn("Jayankondam");
        when(localPartner.getServiceState()).thenReturn("Tamil Nadu");
        when(partnerRepository.findByActiveTrueAndAvailableTrue()).thenReturn(List.of(localPartner));

        CourierDispatchService service = new CourierDispatchService(
                assignmentRepository,
                partnerRepository,
                mock(OrderItemRepository.class),
                orderRepository,
                sellerRepository,
                mock(NotificationService.class),
                mock(JavaMailSender.class),
                "");

        service.dispatchSellerOrder(42L, 9L);

        verify(oldAssignment).setCourierPartner(localPartner);
        verify(assignmentRepository).save(oldAssignment);
    }

    @Test
    void keepsDeliveryFeeOnPendingAssignmentWhenNoCourierServesSellerCity() {
        CourierAssignmentRepository assignmentRepository = mock(CourierAssignmentRepository.class);
        CourierPartnerRepository partnerRepository = mock(CourierPartnerRepository.class);
        OrderRepository orderRepository = mock(OrderRepository.class);
        SellerRepository sellerRepository = mock(SellerRepository.class);

        Order order = mock(Order.class);
        when(order.getId()).thenReturn(42L);
        Seller seller = mock(Seller.class);
        when(seller.getId()).thenReturn(9L);
        when(seller.getAddressLine1()).thenReturn("Main street");
        when(seller.getCity()).thenReturn("Jayankondam");
        when(seller.getState()).thenReturn("Tamil Nadu");
        when(seller.getPostalCode()).thenReturn("621802");
        when(seller.getCountry()).thenReturn("India");
        when(orderRepository.findById(42L)).thenReturn(Optional.of(order));
        when(sellerRepository.findById(9L)).thenReturn(Optional.of(seller));
        when(partnerRepository.findByActiveTrueAndAvailableTrue()).thenReturn(List.of());

        CourierPartner oldPartner = mock(CourierPartner.class);
        configureEligiblePartner(oldPartner, true);
        when(oldPartner.getServiceCity()).thenReturn("Chennai");
        when(oldPartner.getServiceState()).thenReturn("Tamil Nadu");
        CourierAssignment assignment = new CourierAssignment();
        assignment.setCourierPartner(oldPartner);
        assignment.setDeliveryPayoutAmount(new BigDecimal("50.00"));
        when(assignmentRepository.findByOrderIdAndSellerId(42L, 9L)).thenReturn(Optional.of(assignment));

        CourierDispatchService service = new CourierDispatchService(
                assignmentRepository,
                partnerRepository,
                mock(OrderItemRepository.class),
                orderRepository,
                sellerRepository,
                mock(NotificationService.class),
                mock(JavaMailSender.class),
                "");

        service.dispatchSellerOrder(42L, 9L);

        assertNull(assignment.getCourierPartner());
        verify(assignmentRepository).save(assignment);
        verify(assignmentRepository, never()).delete(assignment);
        assertEquals(new BigDecimal("50.00"), assignment.getDeliveryPayoutAmount());
    }

    @Test
    void readyForPickupNotifiesAlreadyAssignedCourierByInAppAndEmail() {
        CourierAssignmentRepository assignmentRepository = mock(CourierAssignmentRepository.class);
        CourierPartnerRepository partnerRepository = mock(CourierPartnerRepository.class);
        OrderItemRepository orderItemRepository = mock(OrderItemRepository.class);
        OrderRepository orderRepository = mock(OrderRepository.class);
        SellerRepository sellerRepository = mock(SellerRepository.class);
        NotificationService notificationService = mock(NotificationService.class);
        JavaMailSender mailSender = mock(JavaMailSender.class);

        Order order = mock(Order.class);
        when(order.getId()).thenReturn(42L);
        Address address = mock(Address.class);
        User customer = mock(User.class);
        when(customer.getEmail()).thenReturn("customer@example.com");
        when(order.getUser()).thenReturn(customer);
        when(order.getShippingAddress()).thenReturn(address);
        when(address.getFullName()).thenReturn("Customer One");
        when(address.getAddressLine1()).thenReturn("1 Main Street");
        when(address.getCity()).thenReturn("Chennai");
        when(address.getState()).thenReturn("Tamil Nadu");
        when(address.getPostalCode()).thenReturn("600001");
        when(address.getPhone()).thenReturn("9000000000");

        Seller seller = mock(Seller.class);
        when(seller.getId()).thenReturn(9L);
        when(seller.getShopName()).thenReturn("Seller Shop");
        when(seller.getAddressLine1()).thenReturn("2 Market Road");
        when(seller.getCity()).thenReturn("Chennai");
        when(seller.getState()).thenReturn("Tamil Nadu");
        when(seller.getPostalCode()).thenReturn("600002");

        CourierPartner partner = mock(CourierPartner.class);
        configureEligiblePartner(partner, true);
        when(partner.getId()).thenReturn(7L);
        when(partner.getContactName()).thenReturn("Courier One");
        when(partner.getServiceCity()).thenReturn("Chennai");
        when(partner.getServiceState()).thenReturn("Tamil Nadu");
        User partnerUser = (User) partner.getUser();
        partnerUser.setEmail("courier@example.com");

        CourierAssignment assignment = mock(CourierAssignment.class);
        when(assignment.getCourierPartner()).thenReturn(partner);
        when(assignment.getDeliveryPayoutAmount()).thenReturn(new BigDecimal("25.00"));
        when(orderRepository.findById(42L)).thenReturn(Optional.of(order));
        when(sellerRepository.findById(9L)).thenReturn(Optional.of(seller));
        when(assignmentRepository.findByOrderIdAndSellerId(42L, 9L))
                .thenReturn(Optional.of(assignment));

        CourierDispatchService service = new CourierDispatchService(
                assignmentRepository,
                partnerRepository,
                orderItemRepository,
                orderRepository,
                sellerRepository,
                notificationService,
                mailSender,
                "no-reply@example.com");

        service.notifySellerReadyForPickup(42L, 9L);

        verify(notificationService).courierReadyForPickup(partner, order, seller);
        ArgumentCaptor<SimpleMailMessage> email = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(email.capture());
        assertTrue(email.getValue().getSubject().contains("Pickup ready"));
        assertTrue(email.getValue().getText().contains("ready for pickup"));
        assertTrue(email.getValue().getText().contains("2 Market Road"));
        assertTrue(email.getValue().getText().contains("1 Main Street"));
        assertTrue(email.getValue().getText().contains("Delivery fee paid directly by the seller at pickup: ₹25.00"));
        assertTrue(email.getValue().getText().contains("The seller pays this fee only after the admin payout"));
        assertTrue(email.getValue().getText().contains("Items:"));
    }

    @Test
    void replacesUnverifiedAssignmentWithVerifiedDuplicateInSameServiceCity() {
        CourierAssignmentRepository assignmentRepository = mock(CourierAssignmentRepository.class);
        CourierPartnerRepository partnerRepository = mock(CourierPartnerRepository.class);
        OrderRepository orderRepository = mock(OrderRepository.class);
        SellerRepository sellerRepository = mock(SellerRepository.class);

        Order order = mock(Order.class);
        when(order.getId()).thenReturn(117L);
        Seller seller = mock(Seller.class);
        when(seller.getId()).thenReturn(4L);
        when(seller.getAddressLine1()).thenReturn("Shop street");
        when(seller.getCity()).thenReturn("Chennai");
        when(seller.getState()).thenReturn("Tamil Nadu");
        when(seller.getPostalCode()).thenReturn("600001");
        when(seller.getCountry()).thenReturn("India");
        when(orderRepository.findById(117L)).thenReturn(Optional.of(order));
        when(sellerRepository.findById(4L)).thenReturn(Optional.of(seller));
        CourierAssignment existingAssignment = mock(CourierAssignment.class);
        when(assignmentRepository.findByOrderIdAndSellerId(117L, 4L))
                .thenReturn(Optional.of(existingAssignment));
        CourierPartner unverifiedCourier = mock(CourierPartner.class);
        configureEligiblePartner(unverifiedCourier, false);
        when(unverifiedCourier.getServiceCity()).thenReturn("Chennai");
        when(unverifiedCourier.getServiceState()).thenReturn("Tamil Nadu");
        when(existingAssignment.getCourierPartner()).thenReturn(unverifiedCourier);

        CourierPartner verifiedCourier = mock(CourierPartner.class);
        configureEligiblePartner(verifiedCourier, true);
        when(verifiedCourier.getId()).thenReturn(18L);
        when(verifiedCourier.getServiceCity()).thenReturn("Chennai");
        when(verifiedCourier.getServiceState()).thenReturn("Tamil Nadu");
        when(partnerRepository.findByActiveTrueAndAvailableTrue())
                .thenReturn(List.of(unverifiedCourier, verifiedCourier));

        CourierDispatchService service = new CourierDispatchService(
                assignmentRepository,
                partnerRepository,
                mock(OrderItemRepository.class),
                orderRepository,
                sellerRepository,
                mock(NotificationService.class),
                mock(JavaMailSender.class),
                "");

        service.dispatchSellerOrder(117L, 4L);

        verify(existingAssignment).setCourierPartner(verifiedCourier);
        verify(assignmentRepository).save(existingAssignment);
    }

    private static void configureEligiblePartner(CourierPartner partner, boolean emailVerified) {
        when(partner.isActive()).thenReturn(true);
        when(partner.isAvailable()).thenReturn(true);
        User user = new User();
        user.setEnabled(true);
        user.setEmailVerified(emailVerified);
        Role courierRole = new Role();
        courierRole.setName("COURIER_PARTNER");
        user.getRoles().add(courierRole);
        when(partner.getUser()).thenReturn(user);
    }
}
