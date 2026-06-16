package com.spacebook.dto;

import jakarta.validation.constraints.NotBlank;

public class CancelBookingRequest {
    @NotBlank(message = "Cancellation reason is required")
    private String reason;

    public CancelBookingRequest() {}

    public CancelBookingRequest(String reason) {
        this.reason = reason;
    }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public static CancelBookingRequestBuilder builder() {
        return new CancelBookingRequestBuilder();
    }

    public static class CancelBookingRequestBuilder {
        private String reason;
        public CancelBookingRequestBuilder reason(String reason) { this.reason = reason; return this; }
        public CancelBookingRequest build() { return new CancelBookingRequest(reason); }
    }
}
