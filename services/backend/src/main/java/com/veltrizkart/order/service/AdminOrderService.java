package com.veltrizkart.order.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.veltrizkart.order.dto.AdminPayoutResponse;
import com.veltrizkart.order.dto.AdminRevenueResponse;
import com.veltrizkart.order.dto.OrderResponse;
import com.veltrizkart.order.entity.Order;
import com.veltrizkart.order.entity.OrderItem;
import com.veltrizkart.order.repository.OrderItemRepository;
import com.veltrizkart.order.repository.OrderRepository;
import com.veltrizkart.seller.entity.Seller;

@Service
@Transactional(readOnly = true)
public class AdminOrderService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;

    public AdminOrderService(OrderRepository orderRepository, OrderItemRepository orderItemRepository) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
    }

    public AdminRevenueResponse getPlatformRevenue() {
        BigDecimal totalSales = orderRepository.sumTotalAmount();
        BigDecimal totalCommission = orderRepository.sumCommissionAmount();
        
        List<OrderItem> unsettledItems = orderItemRepository.findBySettledFalse();
        BigDecimal pendingPayouts = calculateTotalPayoutForItems(unsettledItems);

        List<OrderItem> settledItems = orderItemRepository.findBySettledTrue();
        BigDecimal settledPayouts = calculateTotalPayoutForItems(settledItems);

        return new AdminRevenueResponse(
            totalSales != null ? totalSales : BigDecimal.ZERO,
            totalCommission != null ? totalCommission : BigDecimal.ZERO,
            pendingPayouts,
            settledPayouts
        );
    }

    private BigDecimal calculateTotalPayoutForItems(List<OrderItem> items) {
        BigDecimal total = BigDecimal.ZERO;
        for (OrderItem item : items) {
            BigDecimal lineTotal = item.getLineTotal();
            BigDecimal commissionRate = item.getOrder().getCommissionRate();
            BigDecimal itemCommission = lineTotal.multiply(commissionRate)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            BigDecimal itemPayout = lineTotal.subtract(itemCommission);
            total = total.add(itemPayout);
        }
        return total;
    }

    public AdminRevenueResponse getSellerRevenue(Long sellerId) {
        List<OrderItem> items = orderItemRepository.findByProductSellerId(sellerId);
        
        BigDecimal sellerTotalSales = BigDecimal.ZERO;
        BigDecimal sellerTotalCommission = BigDecimal.ZERO;
        BigDecimal sellerPendingPayouts = BigDecimal.ZERO;
        BigDecimal sellerSettledPayouts = BigDecimal.ZERO;

        for (OrderItem item : items) {
            BigDecimal lineTotal = item.getLineTotal();
            BigDecimal commissionRate = item.getOrder().getCommissionRate();
            
            BigDecimal itemCommission = lineTotal.multiply(commissionRate)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            BigDecimal itemPayout = lineTotal.subtract(itemCommission);

            sellerTotalSales = sellerTotalSales.add(lineTotal);
            sellerTotalCommission = sellerTotalCommission.add(itemCommission);
            
            if (item.isSettled()) {
                sellerSettledPayouts = sellerSettledPayouts.add(itemPayout);
            } else {
                sellerPendingPayouts = sellerPendingPayouts.add(itemPayout);
            }
        }

        return new AdminRevenueResponse(
            sellerTotalSales,
            sellerTotalCommission,
            sellerPendingPayouts,
            sellerSettledPayouts
        );
    }

    public List<AdminPayoutResponse> getPendingPayouts() {
        List<OrderItem> unsettledItems = orderItemRepository.findBySettledFalse();
        System.out.println("DEBUG: getPendingPayouts found " + unsettledItems.size() + " unsettled items.");
        
        Map<Seller, List<OrderItem>> itemsBySeller = unsettledItems.stream()
            .collect(Collectors.groupingBy(item -> item.getProduct().getSeller()));
        
        System.out.println("DEBUG: getPendingPayouts mapped to " + itemsBySeller.size() + " sellers.");
            
        return itemsBySeller.entrySet().stream().map(entry -> {
            Seller seller = entry.getKey();
            List<OrderItem> items = entry.getValue();
            
            BigDecimal sellerTotalSales = BigDecimal.ZERO;
            BigDecimal sellerTotalCommission = BigDecimal.ZERO;
            BigDecimal sellerTotalPayouts = BigDecimal.ZERO;

            for (OrderItem item : items) {
                BigDecimal lineTotal = item.getLineTotal();
                BigDecimal commissionRate = item.getOrder().getCommissionRate();
                BigDecimal itemCommission = lineTotal.multiply(commissionRate)
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                BigDecimal itemPayout = lineTotal.subtract(itemCommission);

                sellerTotalSales = sellerTotalSales.add(lineTotal);
                sellerTotalCommission = sellerTotalCommission.add(itemCommission);
                sellerTotalPayouts = sellerTotalPayouts.add(itemPayout);
            }
            
            return new AdminPayoutResponse(
                seller.getId(),
                seller.getShopName(),
                seller.getBusinessEmail(),
                sellerTotalSales,
                sellerTotalCommission,
                sellerTotalPayouts
            );
        }).collect(Collectors.toList());
    }

    @Transactional
    public void settlePayoutsForSeller(Long sellerId) {
        List<OrderItem> unsettledItems = orderItemRepository.findByProductSellerIdAndSettledFalse(sellerId);
        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        for (OrderItem item : unsettledItems) {
            item.setSettled(true);
            item.setSettledAt(now);
        }
        orderItemRepository.saveAll(unsettledItems);
    }

    public List<com.veltrizkart.order.dto.AdminPayoutHistoryResponse> getPayoutHistory() {
        List<OrderItem> settledItems = orderItemRepository.findBySettledTrue();
        
        // Group by seller and settledAt
        // For old records before timestamp tracking, use a default date
        Map<Seller, Map<java.time.LocalDateTime, List<OrderItem>>> grouped = settledItems.stream()
            .collect(Collectors.groupingBy(
                item -> item.getProduct().getSeller(),
                Collectors.groupingBy(item -> item.getSettledAt() != null ? item.getSettledAt() : java.time.LocalDateTime.of(2026, 9, 1, 0, 0))
            ));

        List<com.veltrizkart.order.dto.AdminPayoutHistoryResponse> history = new java.util.ArrayList<>();
        
        for (Map.Entry<Seller, Map<java.time.LocalDateTime, List<OrderItem>>> sellerEntry : grouped.entrySet()) {
            Seller seller = sellerEntry.getKey();
            for (Map.Entry<java.time.LocalDateTime, List<OrderItem>> dateEntry : sellerEntry.getValue().entrySet()) {
                BigDecimal totalAmount = calculateTotalPayoutForItems(dateEntry.getValue());
                history.add(new com.veltrizkart.order.dto.AdminPayoutHistoryResponse(
                    seller.getId(),
                    seller.getShopName(),
                    seller.getBusinessEmail(),
                    totalAmount,
                    dateEntry.getKey()
                ));
            }
        }
        
        // Sort by settledAt descending
        history.sort((a, b) -> b.getSettledAt().compareTo(a.getSettledAt()));
        return history;
    }


    public List<OrderResponse> getAllOrders() {
        return orderRepository.findAll().stream()
            .map(this::mapToResponse)
            .collect(Collectors.toList());
    }

    private OrderResponse mapToResponse(Order order) {
        return new OrderResponse(
            order.getId(),
            order.getStatus(),
            order.getTotalAmount(),
            order.getCommissionRate(),
            order.getCommissionAmount(),
            order.getSellerPayout()
        );
    }
}
