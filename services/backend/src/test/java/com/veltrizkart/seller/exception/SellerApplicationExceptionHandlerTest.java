package com.veltrizkart.seller.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.veltrizkart.seller.service.CashfreePayoutService.PayoutRequestException;

class SellerApplicationExceptionHandlerTest {

    @Test
    void returnsActionableCashfreePayoutError() {
        SellerApplicationExceptionHandler handler = new SellerApplicationExceptionHandler();
        PayoutRequestException exception = new PayoutRequestException(
                "Cashfree blocked this server because its public IP is not allowlisted.",
                true, null);

        ResponseEntity<Map<String, Object>> response = handler.handlePayoutRequest(exception);

        assertEquals(HttpStatus.BAD_GATEWAY, response.getStatusCode());
        assertEquals("CASHFREE_PAYOUT_REJECTED", response.getBody().get("error"));
        assertEquals(exception.getMessage(), response.getBody().get("message"));
    }
}
