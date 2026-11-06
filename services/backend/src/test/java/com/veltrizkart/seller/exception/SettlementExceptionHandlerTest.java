package com.veltrizkart.seller.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

class SettlementExceptionHandlerTest {

    private final SettlementExceptionHandler handler = new SettlementExceptionHandler();

    @Test
    void returnsActionableMessageForInvalidSettlementState() {
        ResponseEntity<Map<String, Object>> response =
                handler.handleInvalidState(new IllegalStateException("No eligible items"));

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals("No eligible items", response.getBody().get("message"));
    }

    @Test
    void unexpectedFailureWarnsAdminNotToRetryWithoutCheckingHistory() {
        ResponseEntity<Map<String, Object>> response =
                handler.handleUnexpectedFailure(new RuntimeException("database unavailable"));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertTrue(((String) response.getBody().get("message")).contains("Check settlement history"));
        assertTrue(((String) response.getBody().get("message")).contains("Reference:"));
        assertEquals("SETTLEMENT_ERROR", response.getBody().get("error"));
    }
}
