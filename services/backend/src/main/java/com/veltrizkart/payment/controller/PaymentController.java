package com.veltrizkart.payment.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.veltrizkart.payment.dto.PaymentResponse;
import com.veltrizkart.payment.exception.PaymentGatewayException;
import com.veltrizkart.payment.service.PaymentService;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {
    private final PaymentService paymentService;
    public PaymentController(PaymentService paymentService) { this.paymentService = paymentService; }

    @PostMapping("/orders/{orderId}")
    public ResponseEntity<PaymentResponse> createPending(Authentication auth, @PathVariable Long orderId) {
        return ResponseEntity.status(201).body(paymentService.createPending(auth.getName(), orderId));
    }

    @PostMapping("/orders/{orderId}/retry")
    public ResponseEntity<PaymentResponse> retryPending(Authentication auth, @PathVariable Long orderId) {
        return ResponseEntity.status(201).body(paymentService.retryPending(auth.getName(), orderId));
    }

    @GetMapping("/orders/{orderId}/verify")
    public ResponseEntity<PaymentResponse> verify(
            Authentication auth,
            @PathVariable Long orderId,
            @RequestParam("cashfree_order_id") String cashfreeOrderId) {
        return ResponseEntity.ok(paymentService.verify(auth.getName(), orderId, cashfreeOrderId));
    }

    @ExceptionHandler(PaymentGatewayException.class)
    public ResponseEntity<java.util.Map<String, String>> handleGatewayFailure(PaymentGatewayException exception) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(java.util.Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<java.util.Map<String, String>> handlePaymentState(IllegalStateException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(java.util.Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<java.util.Map<String, String>> handleInvalidPayment(IllegalArgumentException exception) {
        return ResponseEntity.badRequest().body(java.util.Map.of("message", exception.getMessage()));
    }
}
