package com.spacebook.domain;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * Booking lifecycle status.
 * Uses the state machine: pending → confirmed → completed
 *                          pending → cancelled_guest / cancelled_host / cancelled_admin
 */
public enum BookingStatus {
    PENDING("pending"),
    CONFIRMED("confirmed"),
    COMPLETED("completed"),
    CANCELLED_GUEST("cancelled_guest"),
    CANCELLED_HOST("cancelled_host"),
    CANCELLED_ADMIN("cancelled_admin"),
    EXPIRED("expired"),
    REFUNDED("refunded");

    private final String jsonValue;

    BookingStatus(String jsonValue) {
        this.jsonValue = jsonValue;
    }

    @JsonValue
    public String getJsonValue() {
        return jsonValue;
    }

    @JsonCreator
    public static BookingStatus fromValue(String value) {
        for (BookingStatus status : BookingStatus.values()) {
            if (status.jsonValue.equalsIgnoreCase(value)) {
                return status;
            }
        }
        throw new IllegalArgumentException("Unknown booking status: " + value);
    }
}
