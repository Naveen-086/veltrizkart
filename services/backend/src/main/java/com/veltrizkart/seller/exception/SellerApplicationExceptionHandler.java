package com.veltrizkart.seller.exception;

import java.time.OffsetDateTime;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.MethodArgumentNotValidException;

import com.veltrizkart.seller.service.CashfreePayoutService.PayoutRequestException;

@RestControllerAdvice
public class SellerApplicationExceptionHandler {

    @ExceptionHandler(PayoutRequestException.class)
    public ResponseEntity<Map<String, Object>> handlePayoutRequest(PayoutRequestException exception) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(Map.of(
                "timestamp", OffsetDateTime.now(),
                "status", HttpStatus.BAD_GATEWAY.value(),
                "error", "CASHFREE_PAYOUT_REJECTED",
                "message", exception.getMessage()
        ));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidation(
        MethodArgumentNotValidException exception) {

    Map<String, String> fields = exception.getBindingResult()
        .getFieldErrors()
        .stream()
        .collect(java.util.stream.Collectors.toMap(
            error -> error.getField(),
            error -> error.getDefaultMessage(),
            (first, ignored) -> first
        ));

    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
        "timestamp", OffsetDateTime.now(),
        "status", HttpStatus.BAD_REQUEST.value(),
        "error", "VALIDATION_ERROR",
        "message", "Request validation failed",
        "fields", fields
    ));
    }

    @ExceptionHandler(DuplicateSellerApplicationException.class)
    public ResponseEntity<Map<String, Object>> handleDuplicateApplication(
            DuplicateSellerApplicationException exception) {

        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
                "timestamp", OffsetDateTime.now(),
                "status", HttpStatus.CONFLICT.value(),
                "error", "CONFLICT",
                "message", exception.getMessage()
        ));
    }

    @ExceptionHandler(SellerApplicationStateException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidState(
            SellerApplicationStateException exception) {

        return conflict(exception.getMessage());
    }

    @ExceptionHandler(SellerApplicationNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleNotFound(
            SellerApplicationNotFoundException exception) {

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                "timestamp", OffsetDateTime.now(),
                "status", HttpStatus.NOT_FOUND.value(),
                "error", "NOT_FOUND",
                "message", exception.getMessage()
        ));
    }

    private ResponseEntity<Map<String, Object>> conflict(String message) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
                "timestamp", OffsetDateTime.now(),
                "status", HttpStatus.CONFLICT.value(),
                "error", "CONFLICT",
                "message", message
        ));
    }
}
