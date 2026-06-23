package com.spacebook.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** Top-level shape of a Razorpay webhook POST body. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record RazorpayWebhookPayload(
        String event,
        Payload payload
) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Payload(
            PaymentWrapper payment
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PaymentWrapper(
            PaymentEntity entity
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PaymentEntity(
            String id,
            @JsonProperty("order_id") String orderId,
            Integer amount,
            String status,
            String currency
    ) {}
}
