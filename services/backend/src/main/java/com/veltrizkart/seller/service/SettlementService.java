package com.veltrizkart.seller.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.veltrizkart.order.entity.OrderItem;
import com.veltrizkart.order.entity.Order;
import com.veltrizkart.order.repository.OrderItemRepository;
import com.veltrizkart.courier.entity.CourierAssignment;
import com.veltrizkart.courier.repository.CourierAssignmentRepository;
import com.veltrizkart.seller.entity.Seller;
import com.veltrizkart.seller.entity.Settlement;
import com.veltrizkart.seller.repository.SellerRepository;
import com.veltrizkart.seller.repository.SettlementRepository;
import com.veltrizkart.user.entity.User;
import com.veltrizkart.user.repository.UserRepository;
import com.veltrizkart.notification.service.NotificationService;

@Service
public class SettlementService {

    public record SettlementRequest(Long sellerId, String note) {}

    public record SettlementResponse(
        Long id, Long sellerId, String shopName, Long orderId,
        BigDecimal grossAmount, BigDecimal commissionAmount, BigDecimal netAmount,
        String note, OffsetDateTime settledAt, String settledByName,
        String payoutStatus, String transferId, String providerTransferId,
        String transferUtr, String failureReason, BigDecimal courierPayoutAmount,
        String courierPayoutStatus, String courierTransferId, String courierProviderTransferId,
        String courierTransferUtr, String courierFailureReason
    ) {}

    public record SellerEarningsSummary(
        Long sellerId, String shopName,
        BigDecimal grossRevenue, BigDecimal commissionAmount, BigDecimal netRevenue,
        BigDecimal settledAmount, BigDecimal pendingAmount,
        long totalOrders, long unsettledItems, List<OrderPendingSummary> pendingOrders
    ) {}

    public record OrderPendingSummary(
        Long orderId, BigDecimal grossAmount, BigDecimal commissionAmount,
        BigDecimal courierPayoutAmount, BigDecimal netAmount
    ) {}

    private record PreparedSettlement(
        Long settlementId, String transferId, String beneficiaryId, String method, BigDecimal amount
    ) {}

    private record PendingTransfer(Long settlementId, String transferId, String payoutStatus) {}
    private final SettlementRepository settlementRepository;
    private final SellerRepository sellerRepository;
    private final OrderItemRepository orderItemRepository;
    private final UserRepository userRepository;
    private final CashfreePayoutService cashfreePayoutService;
    private final NotificationService notificationService;
    private final CourierAssignmentRepository courierAssignmentRepository;
    private final TransactionTemplate transactions;

    public SettlementService(SettlementRepository settlementRepository,
            SellerRepository sellerRepository,
            OrderItemRepository orderItemRepository,
            UserRepository userRepository,
            CashfreePayoutService cashfreePayoutService,
            NotificationService notificationService,
            PlatformTransactionManager transactionManager,
            CourierAssignmentRepository courierAssignmentRepository) {
        this.settlementRepository = settlementRepository;
        this.sellerRepository = sellerRepository;
        this.orderItemRepository = orderItemRepository;
        this.userRepository = userRepository;
        this.cashfreePayoutService = cashfreePayoutService;
        this.notificationService = notificationService;
        this.courierAssignmentRepository = courierAssignmentRepository;
        this.transactions = new TransactionTemplate(transactionManager);
    }

    public List<SettlementResponse> createSettlement(String adminEmail, SettlementRequest request) {
        if (request == null || request.sellerId() == null) {
            throw new IllegalArgumentException("Seller ID is required");
        }
        if (request.note() != null && request.note().length() > 1000) {
            throw new IllegalArgumentException("Settlement note must not exceed 1000 characters");
        }
        cashfreePayoutService.validateConfiguration();

        List<Long> orderIds = transactions.execute(transaction -> {
            userRepository.findByEmail(adminEmail)
                    .orElseThrow(() -> new IllegalArgumentException("Admin user not found"));
            Seller seller = sellerRepository.findById(request.sellerId())
                    .orElseThrow(() -> new IllegalArgumentException("Seller not found"));
            if (seller.getCashfreeBeneficiaryId() == null || seller.getPayoutMethod() == null) {
                throw new IllegalStateException("Seller must configure a Cashfree payout destination first");
            }

            List<OrderItem> eligible = orderItemRepository.findEligibleItemsForSettlement(seller.getId());
            if (eligible.isEmpty()) {
                throw new IllegalStateException(
                        "No eligible items: orders must be paid and ready for courier pickup before payout");
            }

            return eligible.stream().map(item -> item.getOrder().getId()).distinct().toList();
        });

        List<SettlementResponse> responses = new ArrayList<>();
        for (Long orderId : orderIds) {
            PreparedSettlement prepared = reserveOrderSettlement(adminEmail, request, orderId);
            if (prepared == null) {
                continue;
            }
            try {
                CashfreePayoutService.TransferResult result = cashfreePayoutService.createTransfer(
                        prepared.transferId(), prepared.beneficiaryId(), prepared.method(), prepared.amount());
                applyTransferResult(prepared.settlementId(), result);
            } catch (CashfreePayoutService.PayoutRequestException exception) {
                if (exception.isRejected()) {
                    markFailed(prepared.settlementId(), exception.getMessage());
                } else {
                    setFailureReason(prepared.settlementId(), exception.getMessage());
                }
            }
            SettlementResponse response = getSettlement(prepared.settlementId());
            transactions.executeWithoutResult(transaction -> settlementRepository.findById(prepared.settlementId())
                    .ifPresent(notificationService::settlementChanged));
            responses.add(response);
        }
        if (responses.isEmpty()) {
            throw new IllegalStateException("Eligible orders were already reserved for payout");
        }
        return responses;
    }

    private PreparedSettlement reserveOrderSettlement(
            String adminEmail, SettlementRequest request, Long orderId) {
        return transactions.execute(transaction -> {
            User admin = userRepository.findByEmail(adminEmail)
                    .orElseThrow(() -> new IllegalArgumentException("Admin user not found"));
            Seller seller = sellerRepository.findById(request.sellerId())
                    .orElseThrow(() -> new IllegalArgumentException("Seller not found"));
            List<OrderItem> eligible = orderItemRepository.findEligibleItemsForSettlementByOrder(
                    seller.getId(), orderId);
            if (eligible.isEmpty()) {
                return null;
            }

            BigDecimal grossAmount = eligible.stream()
                    .map(OrderItem::getLineTotal)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal commissionAmount = grossAmount.multiply(BigDecimal.TEN)
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            CourierAssignment assignment = courierAssignmentRepository
                    .findByOrderIdAndSellerId(orderId, seller.getId()).orElse(null);
            BigDecimal courierAmount = assignment == null
                    ? BigDecimal.ZERO : assignment.getDeliveryPayoutAmount();
            if (courierAmount == null) courierAmount = BigDecimal.ZERO;
            BigDecimal netAmount = grossAmount.subtract(commissionAmount);
            if (netAmount.compareTo(BigDecimal.ONE) < 0) {
                throw new IllegalStateException(
                        "Seller payout after commission must be at least 1 INR for order " + orderId);
            }

            Settlement settlement = new Settlement();
            settlement.setSeller(seller);
            settlement.setSettledBy(admin);
            settlement.setOrderId(orderId);
            settlement.setGrossAmount(grossAmount);
            settlement.setCommissionAmount(commissionAmount);
            settlement.setNetAmount(netAmount);
            settlement.setCourierPayoutAmount(courierAmount);
            settlement.setCourierPayoutStatus(courierAmount.signum() > 0
                    ? "AWAITING_DIRECT_PAYMENT" : "NOT_REQUIRED");
            settlement.setNote(request.note());
            settlement.setSettledAt(OffsetDateTime.now());
            settlement.setPayoutStatus("PROCESSING");
            settlement.setTransferId("VKSTL_" + UUID.randomUUID().toString().replace("-", ""));
            Settlement saved = settlementRepository.saveAndFlush(settlement);

            for (OrderItem item : eligible) {
                item.setSettlementId(saved.getId());
            }
            orderItemRepository.saveAll(eligible);
            return new PreparedSettlement(saved.getId(), saved.getTransferId(), seller.getCashfreeBeneficiaryId(),
                    seller.getPayoutMethod(), netAmount);
        });
    }

    public SettlementResponse refreshSettlementStatus(Long settlementId) {
        PendingTransfer pending = transactions.execute(transaction -> {
            Settlement settlement = settlementRepository.findById(settlementId)
                    .orElseThrow(() -> new IllegalArgumentException("Settlement not found"));
            return new PendingTransfer(settlement.getId(), settlement.getTransferId(), settlement.getPayoutStatus());
        });

        if ("PROCESSING".equals(pending.payoutStatus())) {
            try {
                applyTransferResult(pending.settlementId(),
                        cashfreePayoutService.getTransferStatus(pending.transferId()));
            } catch (CashfreePayoutService.PayoutRequestException exception) {
                setFailureReason(pending.settlementId(), exception.getMessage());
            }
        }
        SettlementResponse response = getSettlement(settlementId);
        if (!pending.payoutStatus().equals(response.payoutStatus())) {
            transactions.executeWithoutResult(transaction -> settlementRepository.findById(settlementId)
                    .ifPresent(notificationService::settlementChanged));
        }
        return response;
    }

    public List<SettlementResponse> getAllSettlements() {
        return transactions.execute(transaction -> settlementRepository.findAllByOrderBySettledAtDesc()
                .stream().map(this::toResponse).toList());
    }

    public List<SettlementResponse> getSellerSettlements(Long sellerId) {
        return transactions.execute(transaction -> settlementRepository.findBySellerIdOrderBySettledAtDesc(sellerId)
                .stream().map(this::toResponse).toList());
    }

    public List<SettlementResponse> getMySettlements(String email) {
        Long sellerId = transactions.execute(transaction -> {
            User user = userRepository.findByEmail(email)
                    .orElseThrow(() -> new IllegalArgumentException("User not found"));
            return sellerRepository.findByUserId(user.getId())
                    .orElseThrow(() -> new IllegalStateException("Seller account not found")).getId();
        });
        return getSellerSettlements(sellerId);
    }

    public SellerEarningsSummary getMyEarnings(String email) {
        return transactions.execute(transaction -> {
            User user = userRepository.findByEmail(email)
                    .orElseThrow(() -> new IllegalArgumentException("User not found"));
            Seller seller = sellerRepository.findByUserId(user.getId())
                    .orElseThrow(() -> new IllegalStateException("Seller account not found"));
            return computeEarnings(seller);
        });
    }

    public List<SellerEarningsSummary> getAllSellerEarnings() {
        return transactions.execute(transaction -> sellerRepository.findAll().stream()
                .map(this::computeEarnings).toList());
    }

    private SellerEarningsSummary computeEarnings(Seller seller) {
        List<OrderItem> paidItems = orderItemRepository.findPaidItemsForSeller(seller.getId());
        BigDecimal grossRevenue = paidItems.stream()
                .map(OrderItem::getLineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal commissionAmount = grossRevenue.multiply(BigDecimal.TEN)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        BigDecimal netRevenue = grossRevenue.subtract(commissionAmount);

        List<OrderItem> eligibleOrSettled = orderItemRepository.findPaidReadyForPickupItemsForSeller(seller.getId());
        BigDecimal settledAmount = settlementRepository.findBySellerIdOrderBySettledAtDesc(seller.getId()).stream()
                .filter(settlement -> "SUCCESS".equals(settlement.getPayoutStatus()))
                .map(Settlement::getNetAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        List<OrderItem> payable = eligibleOrSettled.stream()
                .filter(item -> !item.isSettled() && item.getSettlementId() == null)
                .toList();
        Map<Long, List<OrderItem>> payableByOrder = new LinkedHashMap<>();
        for (OrderItem item : payable) {
            payableByOrder.computeIfAbsent(item.getOrder().getId(), ignored -> new ArrayList<>()).add(item);
        }
        List<OrderPendingSummary> pendingOrders = payableByOrder.entrySet().stream()
                .map(entry -> {
                    BigDecimal orderGross = entry.getValue().stream()
                            .map(OrderItem::getLineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
                    BigDecimal orderCommission = orderGross.multiply(BigDecimal.TEN)
                            .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                    BigDecimal courierAmount = courierAssignmentRepository
                            .findByOrderIdAndSellerId(entry.getKey(), seller.getId())
                            .map(assignment -> assignment.getDeliveryPayoutAmount())
                            .orElse(BigDecimal.ZERO);
                    return new OrderPendingSummary(
                            entry.getKey(), orderGross, orderCommission,
                            courierAmount, orderGross.subtract(orderCommission));
                })
                .toList();
        BigDecimal pendingAmount = pendingOrders.stream()
                .map(OrderPendingSummary::netAmount).reduce(BigDecimal.ZERO, BigDecimal::add);

        return new SellerEarningsSummary(
            seller.getId(), seller.getShopName(),
            grossRevenue, commissionAmount, netRevenue,
            settledAmount, pendingAmount,
            orderItemRepository.countPaidOrdersForSeller(seller.getId()),
            payable.size(), pendingOrders
        );
    }

    private void applyTransferResult(Long settlementId, CashfreePayoutService.TransferResult result) {
        transactions.executeWithoutResult(transaction -> {
            Settlement settlement = settlementRepository.findById(settlementId)
                    .orElseThrow(() -> new IllegalArgumentException("Settlement not found"));
            if (!"PROCESSING".equals(settlement.getPayoutStatus())) {
                return;
            }
            if (result.providerTransferId() != null) {
                settlement.setProviderTransferId(result.providerTransferId());
            }
            if (result.utr() != null) {
                settlement.setTransferUtr(result.utr());
            }

            String providerStatus = result.status() == null ? "" : result.status().toUpperCase();
            if ("SUCCESS".equals(providerStatus)) {
                OffsetDateTime settledAt = OffsetDateTime.now();
                settlement.setPayoutStatus("SUCCESS");
                settlement.setSettledAt(settledAt);
                settlement.setFailureReason(null);
                List<OrderItem> items = orderItemRepository.findBySettlementId(settlementId);
                for (OrderItem item : items) {
                    item.setSettled(true);
                    item.setSettledAt(settledAt.toLocalDateTime());
                }
                orderItemRepository.saveAll(items);
            } else if ("FAILED".equals(providerStatus) || "REJECTED".equals(providerStatus)
                    || "REVERSED".equals(providerStatus)) {
                String code = result.statusCode() == null ? providerStatus : result.statusCode();
                settlement.setPayoutStatus("FAILED");
                settlement.setFailureReason("Cashfree reported a failed transfer (" + code + ")");
                releaseItems(settlementId);
            } else {
                settlement.setPayoutStatus("PROCESSING");
                settlement.setFailureReason(null);
            }
            settlementRepository.save(settlement);
        });
    }

    private void markFailed(Long settlementId, String reason) {
        transactions.executeWithoutResult(transaction -> {
            Settlement settlement = settlementRepository.findById(settlementId)
                    .orElseThrow(() -> new IllegalArgumentException("Settlement not found"));
            if ("PROCESSING".equals(settlement.getPayoutStatus())) {
                settlement.setPayoutStatus("FAILED");
                settlement.setFailureReason(reason);
                releaseItems(settlementId);
                settlementRepository.save(settlement);
            }
        });
    }

    private void setFailureReason(Long settlementId, String reason) {
        transactions.executeWithoutResult(transaction -> settlementRepository.findById(settlementId)
                .filter(settlement -> "PROCESSING".equals(settlement.getPayoutStatus()))
                .ifPresent(settlement -> {
                    settlement.setFailureReason(reason);
                    settlementRepository.save(settlement);
                }));
    }

    private void releaseItems(Long settlementId) {
        List<OrderItem> items = orderItemRepository.findBySettlementId(settlementId);
        for (OrderItem item : items) {
            item.setSettlementId(null);
        }
        orderItemRepository.saveAll(items);
    }

    private SettlementResponse getSettlement(Long settlementId) {
        return transactions.execute(transaction -> settlementRepository.findById(settlementId)
                .map(this::toResponse)
                .orElseThrow(() -> new IllegalArgumentException("Settlement not found")));
    }

    private SettlementResponse toResponse(Settlement settlement) {
        String adminName = settlement.getSettledBy().getFirstName() + " "
                + (settlement.getSettledBy().getLastName() != null
                    ? settlement.getSettledBy().getLastName() : "");
        return new SettlementResponse(
            settlement.getId(), settlement.getSeller().getId(), settlement.getSeller().getShopName(),
            settlement.getOrderId(),
            settlement.getGrossAmount(), settlement.getCommissionAmount(), settlement.getNetAmount(),
            settlement.getNote(), settlement.getSettledAt(), adminName.trim(),
            settlement.getPayoutStatus(), settlement.getTransferId(), settlement.getProviderTransferId(),
            settlement.getTransferUtr(), settlement.getFailureReason(),
            settlement.getCourierPayoutAmount(), settlement.getCourierPayoutStatus(),
            settlement.getCourierTransferId(), settlement.getCourierProviderTransferId(),
            settlement.getCourierTransferUtr(), settlement.getCourierFailureReason()
        );
    }
}
