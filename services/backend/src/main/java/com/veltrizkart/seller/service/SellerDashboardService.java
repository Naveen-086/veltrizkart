package com.veltrizkart.seller.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.veltrizkart.courier.entity.CourierAssignment;
import com.veltrizkart.courier.repository.CourierAssignmentRepository;
import com.veltrizkart.order.repository.OrderItemRepository;
import com.veltrizkart.seller.dto.SellerRevenueResponse;
import com.veltrizkart.seller.entity.Settlement;
import com.veltrizkart.seller.repository.SellerRepository;
import com.veltrizkart.seller.repository.SettlementRepository;

@Service
@Transactional(readOnly = true)
public class SellerDashboardService {

    private final OrderItemRepository orderItemRepository;
    private final SellerRepository sellerRepository;
    private final SettlementRepository settlementRepository;
    private final CourierAssignmentRepository courierAssignmentRepository;

    public SellerDashboardService(
            OrderItemRepository orderItemRepository,
            SellerRepository sellerRepository,
            SettlementRepository settlementRepository,
            CourierAssignmentRepository courierAssignmentRepository) {
        this.orderItemRepository = orderItemRepository;
        this.sellerRepository = sellerRepository;
        this.settlementRepository = settlementRepository;
        this.courierAssignmentRepository = courierAssignmentRepository;
    }

    public SellerRevenueResponse getSellerRevenue(Long userId) {
        BigDecimal grossSales = orderItemRepository.sumLineTotalByUserId(userId);
        
        if (grossSales == null) {
            grossSales = BigDecimal.ZERO;
        }

        BigDecimal commissionPaid = grossSales.multiply(new BigDecimal("0.10")).setScale(2, RoundingMode.HALF_UP);
        List<CourierAssignment> assignments = courierAssignmentRepository.findBySellerUserId(userId);
        BigDecimal courierPayoutTotal = assignments.stream()
            .map(CourierAssignment::getDeliveryPayoutAmount)
            .filter(amount -> amount != null)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal netEarnings = grossSales.subtract(commissionPaid).subtract(courierPayoutTotal);

        List<com.veltrizkart.order.entity.OrderItem> unsettledItems = orderItemRepository.findByProduct_Seller_User_IdAndIsSettledFalse(userId);
        BigDecimal pendingSettlement = unsettledItems.stream()
            .map(item -> item.getLineTotal().multiply(new BigDecimal("0.90")))
            .reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
        Set<Long> unsettledOrderIds = unsettledItems.stream()
            .map(item -> item.getOrder().getId())
            .collect(Collectors.toSet());
        BigDecimal pendingCourierPayouts = assignments.stream()
            .filter(assignment -> unsettledOrderIds.contains(assignment.getOrder().getId()))
            .map(CourierAssignment::getDeliveryPayoutAmount)
            .filter(amount -> amount != null)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        pendingSettlement = pendingSettlement.subtract(pendingCourierPayouts).max(BigDecimal.ZERO);

        var seller = sellerRepository.findByUserId(userId)
            .orElseThrow(() -> new IllegalStateException("Seller profile not found"));
        BigDecimal settledSettlement = settlementRepository.findBySellerIdOrderBySettledAtDesc(seller.getId()).stream()
            .filter(settlement -> "SUCCESS".equals(settlement.getPayoutStatus()))
            .map(Settlement::getNetAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new SellerRevenueResponse(grossSales, commissionPaid, netEarnings, pendingSettlement, settledSettlement);
    }

    public java.util.List<com.veltrizkart.seller.dto.SellerPayoutHistoryResponse> getPayoutHistory(Long userId) {
        var seller = sellerRepository.findByUserId(userId)
            .orElseThrow(() -> new IllegalStateException("Seller profile not found"));
        return settlementRepository.findBySellerIdOrderBySettledAtDesc(seller.getId()).stream()
            .filter(settlement -> "SUCCESS".equals(settlement.getPayoutStatus()))
            .map(settlement -> new com.veltrizkart.seller.dto.SellerPayoutHistoryResponse(
                    settlement.getNetAmount(),
                    settlement.getSettledAt().toLocalDateTime()))
            .toList();
    }
}
