package com.veltrizkart.courier.service;

import java.io.IOException;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.HexFormat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.mail.javamail.JavaMailSender;

import com.veltrizkart.courier.entity.CourierAssignment;
import com.veltrizkart.courier.entity.CourierPartner;
import com.veltrizkart.courier.dto.CourierPartnerProfileRequest;
import com.veltrizkart.courier.repository.CourierAssignmentRepository;
import com.veltrizkart.courier.repository.CourierPartnerRepository;
import com.veltrizkart.notification.service.NotificationService;
import com.veltrizkart.order.entity.Order;
import com.veltrizkart.order.repository.OrderItemRepository;
import com.veltrizkart.order.repository.OrderRepository;
import com.veltrizkart.seller.entity.Seller;
import com.veltrizkart.seller.entity.Settlement;
import com.veltrizkart.seller.repository.SettlementRepository;
import com.veltrizkart.user.entity.User;
import com.veltrizkart.user.repository.UserRepository;
import com.veltrizkart.product.image.service.ProductImageStorage;

@ExtendWith(MockitoExtension.class)
class CourierPartnerServiceTest {

    @Mock
    private CourierPartnerRepository partnerRepository;
    @Mock
    private CourierAssignmentRepository assignmentRepository;
    @Mock
    private OrderItemRepository orderItemRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private SettlementRepository settlementRepository;
    @Mock
    private OrderRepository orderRepository;
    @Mock
    private NotificationService notificationService;
    @Mock
    private JavaMailSender mailSender;
    @Mock
    private ProductImageStorage imageStorage;

    private CourierPartnerService service;
    private CourierPartner partner;
    private CourierAssignment assignment;
    private Order order;
    private Settlement settlement;

    @BeforeEach
    void setUp() throws IOException {
        service = new CourierPartnerService(partnerRepository, assignmentRepository,
                orderItemRepository, userRepository, settlementRepository, orderRepository,
                notificationService, mailSender, imageStorage, "shop@example.com");

        User user = new User();
        user.setEmail("courier@example.com");
        ReflectionTestUtils.setField(user, "id", 7L);
        when(userRepository.findByEmail("courier@example.com")).thenReturn(Optional.of(user));

        partner = new CourierPartner();
        ReflectionTestUtils.setField(partner, "id", 14L);
        partner.setUser(user);
        partner.setBusinessName("Fast Courier");
        partner.setContactName("Courier Contact");
        partner.setPhone("9876543210");
        when(partnerRepository.findByUserId(7L)).thenReturn(Optional.of(partner));

        order = new Order();
        ReflectionTestUtils.setField(order, "id", 101L);
        order.setStatus(Order.OrderStatus.READY_FOR_PICKUP);
        User customer = new User();
        customer.setEmail("customer@example.com");
        customer.setFirstName("Customer");
        order.setUser(customer);

        Seller seller = new Seller();
        ReflectionTestUtils.setField(seller, "id", 22L);

        assignment = new CourierAssignment();
        ReflectionTestUtils.setField(assignment, "id", 31L);
        assignment.setOrder(order);
        assignment.setSeller(seller);
        assignment.setCourierPartner(partner);
        lenient().when(imageStorage.save(any(MultipartFile.class))).thenReturn("/uploads/products/proof.png");
        lenient().when(assignmentRepository.findById(31L)).thenReturn(Optional.of(assignment));

        settlement = new Settlement();
        settlement.setPayoutStatus("SUCCESS");
        settlement.setCourierPayoutStatus("AWAITING_DIRECT_PAYMENT");
        lenient().when(settlementRepository.findByOrderIdAndSellerIdOrderByCreatedAtDescIdDesc(101L, 22L))
                .thenReturn(List.of(settlement));
    }

    @Test
    void pickupRequiresSuccessfulAdminSellerPayout() {
        when(settlementRepository.findByOrderIdAndSellerIdOrderByCreatedAtDescIdDesc(101L, 22L))
                .thenReturn(List.of());

        assertThrows(IllegalStateException.class, () -> service.confirmPickup("courier@example.com", 31L));

        org.junit.jupiter.api.Assertions.assertNull(assignment.getPickedUpAt());
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void deliveriesCanBeMappedWhenLegacyOrderHasNoShippingAddress() {
        User customer = new User();
        customer.setEmail("customer@example.com");
        customer.setFirstName("Customer");
        order.setUser(customer);
        when(assignmentRepository.findByCourierPartnerUserIdOrderByAssignedAtDesc(7L))
                .thenReturn(List.of(assignment));
        when(orderItemRepository.findByOrderIdOrderByIdAsc(101L)).thenReturn(List.of());
        when(settlementRepository.findByOrderIdAndSellerIdOrderByCreatedAtDescIdDesc(101L, 22L))
                .thenReturn(List.of());

        var deliveries = service.getDeliveries("courier@example.com");

        assertEquals(1, deliveries.size());
        assertEquals("", deliveries.get(0).deliveryAddress());
        org.junit.jupiter.api.Assertions.assertNull(deliveries.get(0).customerPhone());
    }

    @Test
    void courierCanViewAndUpdateOwnProfileAndServiceAddress() {
        User user = userRepository.findByEmail("courier@example.com").orElseThrow();
        user.setFirstName("Taylor");
        user.setLastName("Courier");
        partner.setServiceAddress("Old street");
        partner.setServiceCity("Old city");
        partner.setServiceState("Old state");
        partner.setBusinessName("Old Courier");
        partner.setContactName("Old Contact");

        var existingProfile = service.getProfile("courier@example.com");
        assertEquals("Taylor", existingProfile.firstName());
        assertEquals("Old street", existingProfile.serviceAddress());

        when(partnerRepository.save(partner)).thenReturn(partner);
        var updatedProfile = service.updateProfile(
                "courier@example.com",
                new CourierPartnerProfileRequest(
                        "Jordan",
                        "Rider",
                        "City Courier",
                        "Jordan Rider",
                        "9876543210",
                        "21 Market Road",
                        "Chennai",
                        "Tamil Nadu"));

        assertEquals("Jordan", updatedProfile.firstName());
        assertEquals("City Courier", updatedProfile.businessName());
        assertEquals("21 Market Road", updatedProfile.serviceAddress());
        assertEquals("Chennai", updatedProfile.serviceCity());
        assertEquals("Tamil Nadu", updatedProfile.serviceState());
        assertEquals("9876543210", user.getPhone());
        verify(partnerRepository).save(partner);
    }

    @Test
    void deliveryResponseUsesLatestMatchingSettlementWithoutAssumingItIsUnique() {
        User customer = new User();
        customer.setEmail("customer@example.com");
        customer.setFirstName("Customer");
        order.setUser(customer);
        assignment.setDeliveryPayoutAmount(new java.math.BigDecimal("25.00"));
        Settlement olderSettlement = new Settlement();
        olderSettlement.setPayoutStatus("SUCCESS");
        olderSettlement.setCourierPayoutStatus("AWAITING_DIRECT_PAYMENT");
        Settlement paidSettlement = new Settlement();
        paidSettlement.setPayoutStatus("SUCCESS");
        paidSettlement.setCourierPayoutStatus("PAID_DIRECTLY_BY_SELLER");
        when(assignmentRepository.findByCourierPartnerUserIdOrderByAssignedAtDesc(7L))
                .thenReturn(List.of(assignment));
        when(orderItemRepository.findByOrderIdOrderByIdAsc(101L)).thenReturn(List.of());
        when(settlementRepository.findByOrderIdAndSellerIdOrderByCreatedAtDescIdDesc(101L, 22L))
                .thenReturn(List.of(olderSettlement, paidSettlement));

        var deliveries = service.getDeliveries("courier@example.com");

        assertEquals(1, deliveries.size());
        assertTrue(deliveries.get(0).courierPaymentConfirmed());
        assertTrue(deliveries.get(0).canPickup());
        org.junit.jupiter.api.Assertions.assertFalse(deliveries.get(0).canConfirmCourierPayment());
    }

    @Test
    void assignedCourierCanConfirmPickupAfterSellerPayoutAndAcknowledgesDirectPayment() {
        assignment.setDeliveryPayoutAmount(new java.math.BigDecimal("25.00"));

        assertThrows(IllegalStateException.class,
                () -> service.confirmPickup("courier@example.com", 31L));
        org.junit.jupiter.api.Assertions.assertNull(assignment.getPickedUpAt());

        service.confirmCourierPayment("courier@example.com", 31L);
        org.junit.jupiter.api.Assertions.assertEquals("PAID_DIRECTLY_BY_SELLER",
                settlement.getCourierPayoutStatus());
        org.junit.jupiter.api.Assertions.assertNull(assignment.getPickedUpAt());

        service.confirmPickup("courier@example.com", 31L);

        assertNotNull(assignment.getPickedUpAt());
        org.junit.jupiter.api.Assertions.assertEquals(Order.OrderStatus.SHIPPED, order.getStatus());
        verify(assignmentRepository).save(assignment);
        verify(settlementRepository).save(settlement);
        verify(orderRepository).save(order);
        verify(notificationService).orderStatusChanged(order, "SHIPPED", "SUCCESS");
    }

    @Test
    void rejectsPickupFromDifferentCourier() {
        CourierPartner differentPartner = new CourierPartner();
        ReflectionTestUtils.setField(differentPartner, "id", 15L);
        when(partnerRepository.findByUserId(7L)).thenReturn(Optional.of(differentPartner));

        assertThrows(IllegalArgumentException.class, () -> service.confirmPickup("courier@example.com", 31L));

        org.junit.jupiter.api.Assertions.assertNull(assignment.getPickedUpAt());
        verify(settlementRepository, never())
                .findByOrderIdAndSellerIdOrderByCreatedAtDescIdDesc(101L, 22L);
    }

    @Test
    void courierCanConfirmDeliveryAfterPickupAndCompletesOrder() {
        order.setStatus(Order.OrderStatus.OUT_FOR_DELIVERY);
        assignment.setPickedUpAt(java.time.OffsetDateTime.now().minusMinutes(5));
        assignment.setOutForDeliveryAt(java.time.OffsetDateTime.now().minusMinutes(2));
        setOtp("123456");
        when(assignmentRepository.findByOrderId(101L)).thenReturn(List.of(assignment));

        service.confirmDelivery("courier@example.com", 31L, "123456", deliveryPhoto());

        assertNotNull(assignment.getDeliveredAt());
        assertEquals("/uploads/products/proof.png", assignment.getDeliveryPhotoUrl());
        assertNull(assignment.getDeliveryOtpHash());
        org.junit.jupiter.api.Assertions.assertEquals(Order.OrderStatus.DELIVERED, order.getStatus());
        verify(assignmentRepository).save(assignment);
        verify(orderRepository).save(order);
        verify(notificationService).orderStatusChanged(order, "DELIVERED", "SUCCESS");
        ArgumentCaptor<SimpleMailMessage> email = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(email.capture());
        assertEquals("customer@example.com", email.getValue().getTo()[0]);
        assertEquals("Your product has been delivered - VeltrizKart order #101",
                email.getValue().getSubject());
        assertTrue(email.getValue().getText().contains("successfully delivered"));
    }

    @Test
    void courierCannotConfirmDeliveryBeforeMarkingOutForDelivery() {
        order.setStatus(Order.OrderStatus.OUT_FOR_DELIVERY);
        assignment.setPickedUpAt(java.time.OffsetDateTime.now().minusMinutes(5));

        assertThrows(IllegalStateException.class,
                () -> service.confirmDelivery("courier@example.com", 31L, "123456", deliveryPhoto()));

        org.junit.jupiter.api.Assertions.assertNull(assignment.getDeliveredAt());
        verify(assignmentRepository, never()).save(assignment);
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void orderStaysShippedUntilEverySellerDeliveryIsConfirmed() {
        order.setStatus(Order.OrderStatus.OUT_FOR_DELIVERY);
        assignment.setPickedUpAt(java.time.OffsetDateTime.now().minusMinutes(5));
        assignment.setOutForDeliveryAt(java.time.OffsetDateTime.now().minusMinutes(2));
        setOtp("123456");
        CourierAssignment otherSellerAssignment = new CourierAssignment();
        otherSellerAssignment.setOrder(order);
        otherSellerAssignment.setPickedUpAt(java.time.OffsetDateTime.now().minusMinutes(3));
        otherSellerAssignment.setOutForDeliveryAt(java.time.OffsetDateTime.now().minusMinutes(1));
        when(assignmentRepository.findByOrderId(101L)).thenReturn(List.of(assignment, otherSellerAssignment));

        service.confirmDelivery("courier@example.com", 31L, "123456", deliveryPhoto());

        assertNotNull(assignment.getDeliveredAt());
        org.junit.jupiter.api.Assertions.assertNull(otherSellerAssignment.getDeliveredAt());
        org.junit.jupiter.api.Assertions.assertEquals(Order.OrderStatus.OUT_FOR_DELIVERY, order.getStatus());
        verify(orderRepository, never()).save(any(Order.class));
        verify(notificationService, never()).orderStatusChanged(any(), any(), any());
    }

    @Test
    void courierMarksOrderOutForDeliveryAfterPickup() {
        order.setStatus(Order.OrderStatus.SHIPPED);
        assignment.setPickedUpAt(java.time.OffsetDateTime.now().minusMinutes(5));

        service.markOutForDelivery("courier@example.com", 31L);

        assertNotNull(assignment.getOutForDeliveryAt());
        org.junit.jupiter.api.Assertions.assertEquals(Order.OrderStatus.OUT_FOR_DELIVERY, order.getStatus());
        verify(assignmentRepository).save(assignment);
        verify(orderRepository).save(order);
        verify(notificationService).orderStatusChanged(order, "OUT_FOR_DELIVERY", "SUCCESS");
        ArgumentCaptor<SimpleMailMessage> email = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(email.capture());
        assertEquals("customer@example.com", email.getValue().getTo()[0]);
        org.junit.jupiter.api.Assertions.assertTrue(email.getValue().getText().contains("Fast Courier"));
        org.junit.jupiter.api.Assertions.assertTrue(email.getValue().getText().contains("9876543210"));
        org.junit.jupiter.api.Assertions.assertFalse(email.getValue().getText().contains("expires"));
        org.junit.jupiter.api.Assertions.assertFalse(email.getValue().getText().contains("minutes"));
        String otp = email.getValue().getText().lines()
                .filter(line -> line.matches("\\d{6}"))
                .findFirst()
                .orElseThrow();
        assertNotNull(assignment.getDeliveryOtpHash());
        org.junit.jupiter.api.Assertions.assertEquals(otpHash(31L, otp), assignment.getDeliveryOtpHash());
    }

    @Test
    void courierMarkOutForDeliveryIsIdempotentForAlreadyUpdatedAssignment() {
        order.setStatus(Order.OrderStatus.OUT_FOR_DELIVERY);
        assignment.setPickedUpAt(java.time.OffsetDateTime.now().minusMinutes(5));
        assignment.setOutForDeliveryAt(java.time.OffsetDateTime.now().minusMinutes(2));

        service.markOutForDelivery("courier@example.com", 31L);

        verify(assignmentRepository, never()).save(any(CourierAssignment.class));
        verify(orderRepository, never()).save(any(Order.class));
        verify(notificationService, never()).orderStatusChanged(any(), any(), any());
    }

    @Test
    void courierCannotMarkOrderOutForDeliveryBeforePickup() {
        order.setStatus(Order.OrderStatus.SHIPPED);

        assertThrows(IllegalStateException.class, () -> service.markOutForDelivery("courier@example.com", 31L));

        org.junit.jupiter.api.Assertions.assertNull(assignment.getOutForDeliveryAt());
        verify(assignmentRepository, never()).save(assignment);
        verify(orderRepository, never()).save(any(Order.class));
    }

    @Test
    void courierCannotConfirmDeliveryWithWrongOtpAndShowsCorrectError() throws IOException {
        order.setStatus(Order.OrderStatus.OUT_FOR_DELIVERY);
        assignment.setPickedUpAt(OffsetDateTime.now().minusMinutes(5));
        assignment.setOutForDeliveryAt(OffsetDateTime.now().minusMinutes(2));
        setOtp("123456");

        CourierPartnerService.InvalidDeliveryOtpException exception = assertThrows(
                CourierPartnerService.InvalidDeliveryOtpException.class,
                () -> service.confirmDelivery("courier@example.com", 31L, "000000", deliveryPhoto()));

        assertEquals(
                "The customer delivery OTP is incorrect. Verify it with the customer and try again.",
                exception.getMessage());
        assertEquals(1, assignment.getDeliveryOtpAttempts());
        org.junit.jupiter.api.Assertions.assertNull(assignment.getDeliveredAt());
        verify(imageStorage, never()).save(any(MultipartFile.class));
    }

    @Test
    void deliveryOtpDoesNotExpire() {
        order.setStatus(Order.OrderStatus.OUT_FOR_DELIVERY);
        assignment.setPickedUpAt(OffsetDateTime.now().minusDays(2));
        assignment.setOutForDeliveryAt(OffsetDateTime.now().minusDays(1));
        setOtp("123456");

        service.confirmDelivery("courier@example.com", 31L, "123456", deliveryPhoto());

        assertNotNull(assignment.getDeliveredAt());
        assertNull(assignment.getDeliveryOtpHash());
    }

    @Test
    void courierCannotConfirmDeliveryWithoutProductPhoto() throws IOException {
        order.setStatus(Order.OrderStatus.OUT_FOR_DELIVERY);
        assignment.setPickedUpAt(OffsetDateTime.now().minusMinutes(5));
        assignment.setOutForDeliveryAt(OffsetDateTime.now().minusMinutes(2));
        setOtp("123456");

        assertThrows(IllegalArgumentException.class,
                () -> service.confirmDelivery("courier@example.com", 31L, "123456", null));

        org.junit.jupiter.api.Assertions.assertNull(assignment.getDeliveredAt());
        verify(imageStorage, never()).save(any(MultipartFile.class));
    }

    @Test
    void disabledPartnerCannotSeeAssignedDeliveryDetails() {
        partner.setActive(false);

        assertTrue(service.getDeliveries("courier@example.com").isEmpty());

        verify(assignmentRepository, never()).findByCourierPartnerUserIdOrderByAssignedAtDesc(7L);
    }

    private void setOtp(String otp) {
        assignment.setDeliveryOtpHash(otpHash(31L, otp));
        assignment.setDeliveryOtpAttempts(0);
    }

    private String otpHash(Long assignmentId, String otp) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest((assignmentId + ":" + otp).getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private MultipartFile deliveryPhoto() {
        return new MockMultipartFile("photo", "opened-product.jpg", "image/jpeg",
                new byte[] {(byte) 0xff, (byte) 0xd8, (byte) 0xff, 1, 2, 3});
    }
}
