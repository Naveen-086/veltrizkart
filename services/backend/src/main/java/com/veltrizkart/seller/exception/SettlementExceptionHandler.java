package com.veltrizkart.seller.exception;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.veltrizkart.seller.controller.SettlementController;

@RestControllerAdvice(assignableTypes = SettlementController.class)
public class SettlementExceptionHandler {

    private static final Logger logger = LoggerFactory.getLogger(SettlementExceptionHandler.class);

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidRequest(IllegalArgumentException exception) {
        return response(HttpStatus.BAD_REQUEST, "INVALID_SETTLEMENT_REQUEST", exception.getMessage());
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, Object>> handleInvalidState(IllegalStateException exception) {
        return response(HttpStatus.CONFLICT, "SETTLEMENT_NOT_AVAILABLE", exception.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleUnexpectedFailure(Exception exception) {
        String reference = UUID.randomUUID().toString();
        logger.error("Settlement request failed; reference={}", reference, exception);
        return response(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "SETTLEMENT_ERROR",
                "Settlement could not be confirmed. Check settlement history before retrying because "
                        + "the payout may already have been submitted. Reference: " + reference);
    }

    private ResponseEntity<Map<String, Object>> response(HttpStatus status, String error, String message) {
        return ResponseEntity.status(status).body(Map.of(
                "timestamp", OffsetDateTime.now(),
                "status", status.value(),
                "error", error,
                "message", message == null || message.isBlank() ? "Settlement request failed" : message));
    }
}
