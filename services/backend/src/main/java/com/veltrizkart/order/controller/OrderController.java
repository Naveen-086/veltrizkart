package com.veltrizkart.order.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.veltrizkart.order.dto.OrderDetailResponse;
import com.veltrizkart.order.dto.CourierPayoutRequest;
import com.veltrizkart.order.dto.OrderRequest;
import com.veltrizkart.order.dto.OrderResponse;
import com.veltrizkart.order.entity.Order.OrderStatus;
import com.veltrizkart.order.service.OrderService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderService orderService;
    public OrderController(OrderService orderService) { this.orderService = orderService; }
    @PostMapping
    public ResponseEntity<OrderResponse> place(Authentication auth, @Valid @RequestBody OrderRequest request) {
        return ResponseEntity.status(201).body(orderService.place(auth.getName(), request));
    }
    @GetMapping
    public ResponseEntity<List<OrderDetailResponse>> mine(Authentication auth) {
        return ResponseEntity.ok(orderService.getMine(auth.getName()));
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<OrderDetailResponse> mineById(
            Authentication auth, @PathVariable Long orderId) {
        return ResponseEntity.ok(orderService.getMineById(auth.getName(), orderId));
    }

    @PutMapping("/{orderId}/cancel")
    public ResponseEntity<OrderResponse> cancel(
            Authentication auth, @PathVariable Long orderId) {
        return ResponseEntity.ok(orderService.cancel(auth.getName(), orderId));
    }

    @GetMapping("/seller")
    public ResponseEntity<List<OrderDetailResponse>> sellerOrders(Authentication auth) {
        return ResponseEntity.ok(orderService.getSellerOrders(auth.getName()));
    }

    @PutMapping("/seller/{orderId}/status")
    public ResponseEntity<OrderResponse> updateSellerStatus(
            Authentication auth,
            @PathVariable Long orderId,
            @RequestParam OrderStatus status) {
        return ResponseEntity.ok(orderService.updateSellerStatus(auth.getName(), orderId, status));
    }

    @PutMapping("/seller/{orderId}/courier-payout")
    public ResponseEntity<java.math.BigDecimal> updateSellerCourierPayout(
            Authentication auth,
            @PathVariable Long orderId,
            @Valid @RequestBody CourierPayoutRequest request) {
        return ResponseEntity.ok(orderService.updateSellerCourierPayout(
                auth.getName(), orderId, request.amount()));
    }

    @PostMapping("/seller/{orderId}/courier/assignment/retry")
    public ResponseEntity<Void> retrySellerCourierAssignment(
            Authentication auth,
            @PathVariable Long orderId) {
        orderService.retrySellerCourierAssignment(auth.getName(), orderId);
        return ResponseEntity.noContent().build();
    }
}
