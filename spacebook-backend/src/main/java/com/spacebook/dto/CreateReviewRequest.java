package com.spacebook.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public class CreateReviewRequest {
    @NotNull(message = "Booking ID is required")
    private UUID bookingId;

    @Min(value = 1, message = "Rating must be at least 1")
    @Max(value = 5, message = "Rating must be at most 5")
    private int rating;

    private String comment;

    public CreateReviewRequest() {}

    public CreateReviewRequest(UUID bookingId, int rating, String comment) {
        this.bookingId = bookingId;
        this.rating = rating;
        this.comment = comment;
    }

    public UUID getBookingId() { return bookingId; }
    public void setBookingId(UUID bookingId) { this.bookingId = bookingId; }

    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }

    public static CreateReviewRequestBuilder builder() {
        return new CreateReviewRequestBuilder();
    }

    public static class CreateReviewRequestBuilder {
        private UUID bookingId;
        private int rating;
        private String comment;

        public CreateReviewRequestBuilder bookingId(UUID bookingId) { this.bookingId = bookingId; return this; }
        public CreateReviewRequestBuilder rating(int rating) { this.rating = rating; return this; }
        public CreateReviewRequestBuilder comment(String comment) { this.comment = comment; return this; }

        public CreateReviewRequest build() {
            return new CreateReviewRequest(bookingId, rating, comment);
        }
    }
}
