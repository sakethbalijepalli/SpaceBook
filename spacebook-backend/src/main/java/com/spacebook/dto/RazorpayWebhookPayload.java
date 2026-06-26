package com.spacebook.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** Top-level shape of a Razorpay webhook POST body. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record RazorpayWebhookPayload(
        String event,
        Payload payload
) {

    /** The {@code payload} object of the webhook, wrapping the payment data. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Payload(
            PaymentWrapper payment
    ) {}

    /** Wrapper around the payment {@code entity} as nested by Razorpay. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PaymentWrapper(
            PaymentEntity entity
    ) {}

    /** The payment entity carrying the captured payment details. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PaymentEntity(
            String id,
            @JsonProperty("order_id") String orderId,
            Integer amount,
            String status,
            String currency
    ) {}
}
