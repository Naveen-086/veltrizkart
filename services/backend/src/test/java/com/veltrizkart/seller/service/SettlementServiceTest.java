package com.veltrizkart.seller.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.test.util.ReflectionTestUtils;

import com.veltrizkart.order.entity.OrderItem;
import com.veltrizkart.order.repository.OrderItemRepository;
import com.veltrizkart.order.entity.Order;
import com.veltrizkart.courier.entity.CourierAssignment;
import com.veltrizkart.courier.entity.CourierPartner;
import com.veltrizkart.courier.repository.CourierAssignmentRepository;
import com.veltrizkart.seller.entity.Seller;
import com.veltrizkart.seller.entity.Settlement;
import com.veltrizkart.seller.repository.SellerRepository;
import com.veltrizkart.seller.repository.SettlementRepository;
import com.veltrizkart.user.entity.User;
import com.veltrizkart.user.repository.UserRepository;
import com.veltrizkart.notification.service.NotificationService;

@ExtendWith(MockitoExtension.class)
class SettlementServiceTest {

    @Mock
    private SettlementRepository settlementRepository;
    @Mock
    private SellerRepository sellerRepository;
    @Mock
    private OrderItemRepository orderItemRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private CashfreePayoutService cashfreePayoutService;
    @Mock
    private NotificationService notificationService;
    @Mock
    private CourierAssignmentRepository courierAssignmentRepository;
    @Mock
    private PlatformTransactionManager transactionManager;

    private SettlementService service;

    @BeforeEach
    void setUp() {
        when(transactionManager.getTransaction(any(TransactionDefinition.class)))
                .thenReturn(new SimpleTransactionStatus());
        doNothing().when(transactionManager).commit(any(TransactionStatus.class));
        service = new SettlementService(settlementRepository, sellerRepository,
                orderItemRepository, userRepository, cashfreePayoutService,
                notificationService, transactionManager, courierAssignmentRepository);
    }

    @Test
    void processingCashfreeTransferReservesItemsWithoutMarkingThemSettled() {
        User admin = new User();
        admin.setFirstName("Admin");
        admin.setLastName("User");
        Seller seller = new Seller();
        ReflectionTestUtils.setField(seller, "id", 11L);
        seller.setShopName("North Star Foods");
        seller.setPayoutMethod("UPI");
        seller.setCashfreeBeneficiaryId("VK_123");
        Order order = new Order();
        ReflectionTestUtils.setField(order, "id", 101L);
        OrderItem item = new OrderItem();
        item.setOrder(order);
        item.setLineTotal(new BigDecimal("10.00"));
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));
        when(sellerRepository.findById(11L)).thenReturn(Optional.of(seller));
        when(orderItemRepository.findEligibleItemsForSettlement(11L)).thenReturn(List.of(item));
        when(orderItemRepository.findEligibleItemsForSettlementByOrder(11L, 101L)).thenReturn(List.of(item));
        when(settlementRepository.saveAndFlush(any(Settlement.class))).thenAnswer(invocation -> {
            Settlement saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 52L);
            when(settlementRepository.findById(52L)).thenReturn(Optional.of(saved));
            return saved;
        });
        when(cashfreePayoutService.createTransfer(anyString(), anyString(), anyString(), any(BigDecimal.class)))
                .thenReturn(new CashfreePayoutService.TransferResult("RECEIVED", "cf-52", null, "RECEIVED"));

        List<SettlementService.SettlementResponse> responses = service.createSettlement(
                "admin@example.com", new SettlementService.SettlementRequest(11L, "weekly payout"));

        SettlementService.SettlementResponse response = responses.get(0);
        assertEquals(1, responses.size());
        assertEquals("PROCESSING", response.payoutStatus());
        assertFalse(item.isSettled());
        assertEquals(52L, item.getSettlementId());
        assertEquals(101L, response.orderId());
        assertEquals(new BigDecimal("9.00"), response.netAmount());
        verify(cashfreePayoutService).createTransfer(
                response.transferId(), "VK_123", "UPI", new BigDecimal("9.00"));
    }


    @Test
    void createsAndTransfersOneSettlementForEachReadyForPickupOrder() {
        User admin = new User();
        admin.setFirstName("Admin");
        admin.setLastName("User");
        Seller seller = new Seller();
        ReflectionTestUtils.setField(seller, "id", 11L);
        seller.setShopName("North Star Foods");
        seller.setPayoutMethod("UPI");
        seller.setCashfreeBeneficiaryId("VK_123");

        Order firstOrder = order(101L);
        Order secondOrder = order(102L);
        OrderItem firstItem = orderItem(firstOrder, "100.00");
        OrderItem secondItem = orderItem(secondOrder, "200.00");
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));
        when(sellerRepository.findById(11L)).thenReturn(Optional.of(seller));
        when(orderItemRepository.findEligibleItemsForSettlement(11L))
                .thenReturn(List.of(firstItem, secondItem));
        when(orderItemRepository.findEligibleItemsForSettlementByOrder(11L, 101L))
                .thenReturn(List.of(firstItem));
        when(orderItemRepository.findEligibleItemsForSettlementByOrder(11L, 102L))
                .thenReturn(List.of(secondItem));
        Map<Long, Settlement> savedSettlements = new HashMap<>();
        AtomicLong settlementIds = new AtomicLong(1);
        when(settlementRepository.saveAndFlush(any(Settlement.class))).thenAnswer(invocation -> {
            Settlement saved = invocation.getArgument(0);
            long id = settlementIds.getAndIncrement();
            ReflectionTestUtils.setField(saved, "id", id);
            savedSettlements.put(id, saved);
            return saved;
        });
        when(settlementRepository.findById(any())).thenAnswer(invocation ->
                Optional.ofNullable(savedSettlements.get(invocation.getArgument(0))));
        when(cashfreePayoutService.createTransfer(anyString(), anyString(), anyString(), any(BigDecimal.class)))
                .thenReturn(new CashfreePayoutService.TransferResult("RECEIVED", "cf-transfer", null, "RECEIVED"));

        List<SettlementService.SettlementResponse> responses = service.createSettlement(
                "admin@example.com", new SettlementService.SettlementRequest(11L, "weekly payout"));

        assertEquals(2, responses.size());
        assertEquals(List.of(101L, 102L), responses.stream()
                .map(SettlementService.SettlementResponse::orderId).toList());
        assertEquals(List.of(new BigDecimal("90.00"), new BigDecimal("180.00")), responses.stream()
                .map(SettlementService.SettlementResponse::netAmount).toList());
        ArgumentCaptor<BigDecimal> amounts = ArgumentCaptor.forClass(BigDecimal.class);
        verify(cashfreePayoutService, times(2))
                .createTransfer(anyString(), org.mockito.ArgumentMatchers.eq("VK_123"),
                        org.mockito.ArgumentMatchers.eq("UPI"), amounts.capture());
        assertEquals(List.of(new BigDecimal("90.00"), new BigDecimal("180.00")), amounts.getAllValues());
        assertEquals(1L, firstItem.getSettlementId());
        assertEquals(2L, secondItem.getSettlementId());
    }

    @Test
    void paysSellerGrossLessCommissionAndDoesNotTransferCourierFee() {
        User admin = new User();
        admin.setFirstName("Admin");
        Seller seller = new Seller();
        ReflectionTestUtils.setField(seller, "id", 11L);
        seller.setPayoutMethod("UPI");
        seller.setCashfreeBeneficiaryId("seller-beneficiary");
        Order order = order(103L);
        OrderItem item = orderItem(order, "100.00");
        CourierAssignment assignment = new CourierAssignment();
        assignment.setOrder(order);
        assignment.setSeller(seller);
        assignment.setDeliveryPayoutAmount(new BigDecimal("10.00"));
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));
        when(sellerRepository.findById(11L)).thenReturn(Optional.of(seller));
        when(orderItemRepository.findEligibleItemsForSettlement(11L)).thenReturn(List.of(item));
        when(orderItemRepository.findEligibleItemsForSettlementByOrder(11L, 103L)).thenReturn(List.of(item));
        when(courierAssignmentRepository.findByOrderIdAndSellerId(103L, 11L))
                .thenReturn(Optional.of(assignment));
        when(settlementRepository.saveAndFlush(any(Settlement.class))).thenAnswer(invocation -> {
            Settlement saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 53L);
            when(settlementRepository.findById(53L)).thenReturn(Optional.of(saved));
            return saved;
        });
        when(orderItemRepository.findBySettlementId(53L)).thenReturn(List.of(item));
        when(cashfreePayoutService.createTransfer(anyString(), anyString(), anyString(), any(BigDecimal.class)))
                .thenReturn(new CashfreePayoutService.TransferResult("SUCCESS", "seller-transfer", "seller-utr", null));

        List<SettlementService.SettlementResponse> responses = service.createSettlement(
                "admin@example.com", new SettlementService.SettlementRequest(11L, "order payout"));

        assertEquals(new BigDecimal("90.00"), responses.get(0).netAmount());
        assertEquals(new BigDecimal("10.00"), responses.get(0).courierPayoutAmount());
        assertEquals("AWAITING_DIRECT_PAYMENT", responses.get(0).courierPayoutStatus());
        verify(cashfreePayoutService).createTransfer(
                responses.get(0).transferId(), "seller-beneficiary", "UPI", new BigDecimal("90.00"));
        verify(cashfreePayoutService, times(1)).createTransfer(
                anyString(), anyString(), anyString(), any(BigDecimal.class));
        assertTrue(item.isSettled());
    }

    @Test
    void earningsIncludePaidOrdersBeforePickupWhilePendingPayoutRemainsPickupGated() {
        User sellerUser = new User();
        sellerUser.setEmail("seller@example.com");
        ReflectionTestUtils.setField(sellerUser, "id", 7L);
        Seller seller = new Seller();
        seller.setUser(sellerUser);
        ReflectionTestUtils.setField(seller, "id", 11L);

        OrderItem confirmedItem = new OrderItem();
        confirmedItem.setLineTotal(new BigDecimal("100.00"));
        OrderItem deliveredItem = new OrderItem();
        deliveredItem.setLineTotal(new BigDecimal("40.00"));
        deliveredItem.setOrder(order(201L));
        OrderItem secondDeliveredItem = new OrderItem();
        secondDeliveredItem.setLineTotal(new BigDecimal("60.00"));
        secondDeliveredItem.setOrder(order(202L));

        when(userRepository.findByEmail("seller@example.com")).thenReturn(Optional.of(sellerUser));
        when(sellerRepository.findByUserId(7L)).thenReturn(Optional.of(seller));
        when(orderItemRepository.findPaidItemsForSeller(11L))
                .thenReturn(List.of(confirmedItem, deliveredItem, secondDeliveredItem));
        when(orderItemRepository.findPaidReadyForPickupItemsForSeller(11L))
                .thenReturn(List.of(deliveredItem, secondDeliveredItem));
        when(orderItemRepository.countPaidOrdersForSeller(11L)).thenReturn(2L);

        SettlementService.SellerEarningsSummary earnings = service.getMyEarnings("seller@example.com");

        assertEquals(new BigDecimal("200.00"), earnings.grossRevenue());
        assertEquals(new BigDecimal("20.00"), earnings.commissionAmount());
        assertEquals(new BigDecimal("180.00"), earnings.netRevenue());
        assertEquals(new BigDecimal("90.00"), earnings.pendingAmount());
        assertEquals(2L, earnings.totalOrders());
        assertEquals(List.of(201L, 202L), earnings.pendingOrders().stream()
                .map(SettlementService.OrderPendingSummary::orderId).toList());
        assertEquals(List.of(new BigDecimal("36.00"), new BigDecimal("54.00")), earnings.pendingOrders().stream()
                .map(SettlementService.OrderPendingSummary::netAmount).toList());
    }

    private Order order(Long id) {
        Order order = new Order();
        ReflectionTestUtils.setField(order, "id", id);
        return order;
    }

    private OrderItem orderItem(Order order, String lineTotal) {
        OrderItem item = new OrderItem();
        item.setOrder(order);
        item.setLineTotal(new BigDecimal(lineTotal));
        return item;
    }
}
