package com.veltrizkart.order.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.veltrizkart.order.dto.AdminPayoutResponse;
import com.veltrizkart.order.dto.AdminRevenueResponse;
import com.veltrizkart.order.dto.OrderDetailResponse;
import com.veltrizkart.order.dto.OrderResponse;
import com.veltrizkart.order.service.AdminOrderService;
import com.veltrizkart.order.service.OrderService;
import com.veltrizkart.payment.dto.RefundResponse;
import com.veltrizkart.payment.service.CashfreeRefundService;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminOrderController {

    private final AdminOrderService adminOrderService;
    private final OrderService orderService;
    private final CashfreeRefundService cashfreeRefundService;

    public AdminOrderController(
            AdminOrderService adminOrderService,
            OrderService orderService,
            CashfreeRefundService cashfreeRefundService) {
        this.adminOrderService = adminOrderService;
        this.orderService = orderService;
        this.cashfreeRefundService = cashfreeRefundService;
    }

    @GetMapping("/payouts")
    public List<AdminPayoutResponse> getPendingPayouts() {
        return adminOrderService.getPendingPayouts();
    }

    @GetMapping("/payouts/history")
    public List<com.veltrizkart.order.dto.AdminPayoutHistoryResponse> getPayoutHistory() {
        return adminOrderService.getPayoutHistory();
    }

    @PostMapping("/payouts/{sellerId}/settle")
    public void settlePayoutsForSeller(@PathVariable Long sellerId) {
        adminOrderService.settlePayoutsForSeller(sellerId);
    }

    @GetMapping("/revenue")
    public ResponseEntity<AdminRevenueResponse> getPlatformRevenue() {
        return ResponseEntity.ok(adminOrderService.getPlatformRevenue());
    }

    @GetMapping("/sellers/{id}/revenue")
    public ResponseEntity<AdminRevenueResponse> getSellerRevenue(@PathVariable Long id) {
        return ResponseEntity.ok(adminOrderService.getSellerRevenue(id));
    }

    @GetMapping("/orders")
    public ResponseEntity<List<OrderResponse>> getAllOrders() {
        return ResponseEntity.ok(adminOrderService.getAllOrders());
    }

    @GetMapping("/order-details")
    public ResponseEntity<List<OrderDetailResponse>> getOrderDetails() {
        return ResponseEntity.ok(orderService.getAllForAdmin());
    }

    @PostMapping("/orders/{orderId}/refund")
    public ResponseEntity<RefundResponse> refundOrder(@PathVariable Long orderId) {
        return ResponseEntity.ok(cashfreeRefundService.initiateOrReconcile(orderId));
    }
}
