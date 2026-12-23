package com.spacebook.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RazorpayOrderServiceTest {

    /** HMAC-SHA256 of "order_1|pay_1" with the key "secret", computed outside this codebase. */
    private static final String SIGNATURE = "52115a0d3400de9e86aade1f1b6eba9e8974604f4e267a9e9a16633a4c8dd2cb";

    private final RazorpayOrderService live = new RazorpayOrderService("key", "secret");
    private final RazorpayOrderService local = new RazorpayOrderService("", "");

    @Test
    void acceptsTheSignatureForThisOrderAndPayment() {
        assertTrue(live.isGenuinePayment("order_1", "pay_1", SIGNATURE));
    }

    @Test
    void refusesAnythingElse() {
        assertFalse(live.isGenuinePayment("order_2", "pay_1", SIGNATURE));
        assertFalse(live.isGenuinePayment("order_1", "pay_2", SIGNATURE));
        assertFalse(live.isGenuinePayment("order_1", "pay_1", null));
        assertFalse(live.isGenuinePayment("order_1", "pay_1", "not hex"));
        assertFalse(live.isGenuinePayment("order_mock_1", "pay_1", null));
    }

    @Test
    void withoutKeysOnlyMockOrdersPass() {
        assertTrue(local.isGenuinePayment("order_mock_1", "pay_mock_1", null));
        assertFalse(local.isGenuinePayment("order_1", "pay_1", SIGNATURE));
    }
}
