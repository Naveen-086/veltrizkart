package com.veltrizkart.seller.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class CashfreePayoutServiceTest {

    @Test
    void rejectsPayoutApiHostThatDoesNotMatchEnvironment() {
        assertThrows(IllegalArgumentException.class,
                () -> new CashfreePayoutService(
                        "test-client-id", "test-client-secret",
                        "production", "https://sandbox.cashfree.com/payout"));
    }

    @Test
    void requiresPayoutCredentialsForProductionMode() {
        assertThrows(IllegalStateException.class,
                () -> new CashfreePayoutService("", "", "production", ""));
    }

    @Test
    void extractsCashfreeMessageWithoutIncludingOtherResponseFields() {
        String response = """
                {"code":"ACCESS_DENIED","message":"Payout access is not enabled"}
                """;

        assertEquals("Payout access is not enabled", CashfreePayoutService.extractProviderError(response));
    }

    @Test
    void ignoresMissingOrUnstructuredProviderErrorMessages() {
        assertNull(CashfreePayoutService.extractProviderError(null));
        assertNull(CashfreePayoutService.extractProviderError("Forbidden"));
    }
}
