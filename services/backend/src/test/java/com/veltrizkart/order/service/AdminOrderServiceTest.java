package com.veltrizkart.order.service;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import com.veltrizkart.order.entity.Order;
import com.veltrizkart.order.entity.OrderItem;
import com.veltrizkart.order.repository.OrderItemRepository;
import com.veltrizkart.order.repository.OrderRepository;

@ExtendWith(MockitoExtension.class)
class AdminOrderServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderItemRepository orderItemRepository;

    private AdminOrderService service;

    @BeforeEach
    void setUp() {
        service = new AdminOrderService(orderRepository, orderItemRepository);
    }

    @Test
    void platformRevenueUsesZeroWhenDatabaseHasNoOrders() {
        when(orderRepository.sumTotalAmount()).thenReturn(null);
        when(orderRepository.sumCommissionAmount()).thenReturn(null);
        when(orderItemRepository.findBySettledFalse()).thenReturn(List.of());
        when(orderItemRepository.findBySettledTrue()).thenReturn(List.of());

        var revenue = service.getPlatformRevenue();

        assertEquals(BigDecimal.ZERO, revenue.getTotalSales());
        assertEquals(BigDecimal.ZERO, revenue.getTotalCommission());
        assertEquals(BigDecimal.ZERO, revenue.getPendingPayouts());
        assertEquals(BigDecimal.ZERO, revenue.getSettledPayouts());
    }

    @Test
    void sellerRevenueUsesHistoricalOrderCommissionRate() {
        Order order = new Order();
        order.setCommissionRate(new BigDecimal("10.00"));

        OrderItem item = new OrderItem();
        item.setOrder(order);
        item.setLineTotal(new BigDecimal("2000.00"));
        item.setSettled(false);

        when(orderItemRepository.findByProductSellerId(7L)).thenReturn(List.of(item));

        var revenue = service.getSellerRevenue(7L);

        assertEquals(new BigDecimal("2000.00"), revenue.getTotalSales());
        assertEquals(new BigDecimal("200.00"), revenue.getTotalCommission());
        assertEquals(new BigDecimal("1800.00"), revenue.getPendingPayouts());
        assertEquals(BigDecimal.ZERO, revenue.getSettledPayouts());
    }
}
