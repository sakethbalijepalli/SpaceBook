package com.spacebook.dto;

import java.time.Instant;
import java.util.UUID;

public class ReviewDto {
    private UUID id;
    private UUID bookingId;
    private UUID guestId;
    private UUID spaceId;
    private int rating;
    private String comment;
    private UserDto guest;
    private Instant createdAt;

    public ReviewDto() {}

    public ReviewDto(UUID id, UUID bookingId, UUID guestId, UUID spaceId, int rating, String comment, UserDto guest, Instant createdAt) {
        this.id = id;
        this.bookingId = bookingId;
        this.guestId = guestId;
        this.spaceId = spaceId;
        this.rating = rating;
        this.comment = comment;
        this.guest = guest;
        this.createdAt = createdAt;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getBookingId() { return bookingId; }
    public void setBookingId(UUID bookingId) { this.bookingId = bookingId; }

    public UUID getGuestId() { return guestId; }
    public void setGuestId(UUID guestId) { this.guestId = guestId; }

    public UUID getSpaceId() { return spaceId; }
    public void setSpaceId(UUID spaceId) { this.spaceId = spaceId; }

    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }

    public UserDto getGuest() { return guest; }
    public void setGuest(UserDto guest) { this.guest = guest; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public static ReviewDtoBuilder builder() {
        return new ReviewDtoBuilder();
    }

    public static class ReviewDtoBuilder {
        private UUID id;
        private UUID bookingId;
        private UUID guestId;
        private UUID spaceId;
        private int rating;
        private String comment;
        private UserDto guest;
        private Instant createdAt;

        public ReviewDtoBuilder id(UUID id) { this.id = id; return this; }
        public ReviewDtoBuilder bookingId(UUID bookingId) { this.bookingId = bookingId; return this; }
        public ReviewDtoBuilder guestId(UUID guestId) { this.guestId = guestId; return this; }
        public ReviewDtoBuilder spaceId(UUID spaceId) { this.spaceId = spaceId; return this; }
        public ReviewDtoBuilder rating(int rating) { this.rating = rating; return this; }
        public ReviewDtoBuilder comment(String comment) { this.comment = comment; return this; }
        public ReviewDtoBuilder guest(UserDto guest) { this.guest = guest; return this; }
        public ReviewDtoBuilder createdAt(Instant createdAt) { this.createdAt = createdAt; return this; }

        public ReviewDto build() {
            return new ReviewDto(id, bookingId, guestId, spaceId, rating, comment, guest, createdAt);
        }
    }
}
