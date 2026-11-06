package com.veltrizkart.seller.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class CashfreePayoutServiceTest {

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
