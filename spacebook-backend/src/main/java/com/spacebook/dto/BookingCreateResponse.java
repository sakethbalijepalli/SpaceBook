package com.spacebook.dto;

import java.util.UUID;

public class BookingCreateResponse {
    private UUID bookingId;
    private String razorpayOrderId;
    private int amount; // paise
    private String currency; // "INR"

    public BookingCreateResponse() {}

    public BookingCreateResponse(UUID bookingId, String razorpayOrderId, int amount, String currency) {
        this.bookingId = bookingId;
        this.razorpayOrderId = razorpayOrderId;
        this.amount = amount;
        this.currency = currency;
    }

    public UUID getBookingId() { return bookingId; }
    public void setBookingId(UUID bookingId) { this.bookingId = bookingId; }

    public String getRazorpayOrderId() { return razorpayOrderId; }
    public void setRazorpayOrderId(String razorpayOrderId) { this.razorpayOrderId = razorpayOrderId; }

    public int getAmount() { return amount; }
    public void setAmount(int amount) { this.amount = amount; }

    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }

    public static BookingCreateResponseBuilder builder() {
        return new BookingCreateResponseBuilder();
    }

    public static class BookingCreateResponseBuilder {
        private UUID bookingId;
        private String razorpayOrderId;
        private int amount;
        private String currency;

        public BookingCreateResponseBuilder bookingId(UUID bookingId) { this.bookingId = bookingId; return this; }
        public BookingCreateResponseBuilder razorpayOrderId(String razorpayOrderId) { this.razorpayOrderId = razorpayOrderId; return this; }
        public BookingCreateResponseBuilder amount(int amount) { this.amount = amount; return this; }
        public BookingCreateResponseBuilder currency(String currency) { this.currency = currency; return this; }

        public BookingCreateResponse build() {
            return new BookingCreateResponse(bookingId, razorpayOrderId, amount, currency);
        }
    }
}
