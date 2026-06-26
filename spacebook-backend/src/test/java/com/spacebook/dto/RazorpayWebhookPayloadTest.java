package com.spacebook.dto;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RazorpayWebhookPayloadTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    // ── deserialization ──────────────────────────────────────────────────

    @Test
    void deserialize_paymentCapturedEvent_parsesEventField() throws Exception {
        String json = """
                {
                  "event": "payment.captured",
                  "payload": {
                    "payment": {
                      "entity": {
                        "id": "pay_abc123",
                        "order_id": "order_xyz789",
                        "amount": 150000,
                        "status": "captured",
                        "currency": "INR"
                      }
                    }
                  }
                }
                """;

        RazorpayWebhookPayload payload = objectMapper.readValue(json, RazorpayWebhookPayload.class);

        assertEquals("payment.captured", payload.event());
    }

    @Test
    void deserialize_paymentCapturedEvent_parsesPaymentId() throws Exception {
        String json = """
                {
                  "event": "payment.captured",
                  "payload": {
                    "payment": {
                      "entity": {
                        "id": "pay_abc123",
                        "order_id": "order_xyz789",
                        "amount": 150000,
                        "status": "captured",
                        "currency": "INR"
                      }
                    }
                  }
                }
                """;

        RazorpayWebhookPayload payload = objectMapper.readValue(json, RazorpayWebhookPayload.class);
        RazorpayWebhookPayload.PaymentEntity entity = payload.payload().payment().entity();

        assertEquals("pay_abc123", entity.id());
    }

    @Test
    void deserialize_paymentCapturedEvent_parsesOrderIdFromSnakeCase() throws Exception {
        String json = """
                {
                  "event": "payment.captured",
                  "payload": {
                    "payment": {
                      "entity": {
                        "id": "pay_abc123",
                        "order_id": "order_xyz789",
                        "amount": 150000,
                        "status": "captured",
                        "currency": "INR"
                      }
                    }
                  }
                }
                """;

        RazorpayWebhookPayload payload = objectMapper.readValue(json, RazorpayWebhookPayload.class);

        // @JsonProperty("order_id") must map the snake_case key
        assertEquals("order_xyz789", payload.payload().payment().entity().orderId());
    }

    @Test
    void deserialize_paymentCapturedEvent_parsesAmount() throws Exception {
        String json = """
                {
                  "event": "payment.captured",
                  "payload": {
                    "payment": {
                      "entity": {
                        "id": "pay_abc123",
                        "order_id": "order_xyz789",
                        "amount": 99900,
                        "status": "captured",
                        "currency": "INR"
                      }
                    }
                  }
                }
                """;

        RazorpayWebhookPayload payload = objectMapper.readValue(json, RazorpayWebhookPayload.class);

        assertEquals(99900, payload.payload().payment().entity().amount());
    }

    @Test
    void deserialize_unknownTopLevelFields_ignoredGracefully() throws Exception {
        // @JsonIgnoreProperties(ignoreUnknown = true) should absorb extra fields
        String json = """
                {
                  "event": "payment.captured",
                  "account_id": "acc_extra",
                  "contains": ["payment"],
                  "created_at": 1718000000,
                  "payload": {
                    "payment": {
                      "entity": {
                        "id": "pay_abc123",
                        "order_id": "order_xyz789",
                        "amount": 50000
                      }
                    }
                  }
                }
                """;

        assertDoesNotThrow(() -> objectMapper.readValue(json, RazorpayWebhookPayload.class),
                "Unknown top-level fields must not cause deserialization failure");
    }

    @Test
    void deserialize_unknownEntityFields_ignoredGracefully() throws Exception {
        String json = """
                {
                  "event": "payment.failed",
                  "payload": {
                    "payment": {
                      "entity": {
                        "id": "pay_fail01",
                        "order_id": "order_fail01",
                        "amount": 50000,
                        "status": "failed",
                        "currency": "INR",
                        "method": "upi",
                        "vpa": "user@upi",
                        "description": "Payment failed"
                      }
                    }
                  }
                }
                """;

        RazorpayWebhookPayload payload = objectMapper.readValue(json, RazorpayWebhookPayload.class);
        assertEquals("payment.failed", payload.event());
        assertEquals("pay_fail01", payload.payload().payment().entity().id());
    }

    @Test
    void deserialize_missingAmountField_returnsNullAmount() throws Exception {
        String json = """
                {
                  "event": "payment.captured",
                  "payload": {
                    "payment": {
                      "entity": {
                        "id": "pay_noamt",
                        "order_id": "order_noamt"
                      }
                    }
                  }
                }
                """;

        RazorpayWebhookPayload payload = objectMapper.readValue(json, RazorpayWebhookPayload.class);
        assertNull(payload.payload().payment().entity().amount(),
                "Amount must be null when the field is absent");
    }

    // ── record semantics ─────────────────────────────────────────────────

    @Test
    void paymentEntity_recordFields_accessibleByName() {
        RazorpayWebhookPayload.PaymentEntity entity =
                new RazorpayWebhookPayload.PaymentEntity("pay_1", "order_1", 10000, "captured", "INR");

        assertEquals("pay_1", entity.id());
        assertEquals("order_1", entity.orderId());
        assertEquals(10000, entity.amount());
        assertEquals("captured", entity.status());
        assertEquals("INR", entity.currency());
    }
}