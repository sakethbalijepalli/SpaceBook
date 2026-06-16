package com.spacebook.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/**
 * A review left by a guest after a completed booking.
 */
@Entity
@Table(name = "reviews", indexes = {
    @Index(name = "idx_reviews_space_id", columnList = "space_id"),
    @Index(name = "idx_reviews_guest_id", columnList = "guest_id"),
}, uniqueConstraints = {
    @UniqueConstraint(name = "uk_reviews_booking", columnNames = "booking_id")
})
public class Review {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", nullable = false, unique = true)
    private Booking booking;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "space_id", nullable = false)
    private Space space;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "guest_id", nullable = false)
    private User guest;

    @Column(name = "rating", nullable = false)
    private int rating;

    @Column(name = "comment", columnDefinition = "TEXT")
    private String comment;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
    }

    // Default Constructor
    public Review() {}

    // All-args Constructor
    public Review(UUID id, Booking booking, Space space, User guest, int rating, String comment, Instant createdAt) {
        this.id = id;
        this.booking = booking;
        this.space = space;
        this.guest = guest;
        this.rating = rating;
        this.comment = comment;
        this.createdAt = createdAt;
    }

    // Getters and Setters
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public Booking getBooking() { return booking; }
    public void setBooking(Booking booking) { this.booking = booking; }

    public Space getSpace() { return space; }
    public void setSpace(Space space) { this.space = space; }

    public User getGuest() { return guest; }
    public void setGuest(User guest) { this.guest = guest; }

    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    // Builder
    public static ReviewBuilder builder() {
        return new ReviewBuilder();
    }

    public static class ReviewBuilder {
        private UUID id;
        private Booking booking;
        private Space space;
        private User guest;
        private int rating;
        private String comment;
        private Instant createdAt;

        public ReviewBuilder id(UUID id) { this.id = id; return this; }
        public ReviewBuilder booking(Booking booking) { this.booking = booking; return this; }
        public ReviewBuilder space(Space space) { this.space = space; return this; }
        public ReviewBuilder guest(User guest) { this.guest = guest; return this; }
        public ReviewBuilder rating(int rating) { this.rating = rating; return this; }
        public ReviewBuilder comment(String comment) { this.comment = comment; return this; }
        public ReviewBuilder createdAt(Instant createdAt) { this.createdAt = createdAt; return this; }

        public Review build() {
            return new Review(id, booking, space, guest, rating, comment, createdAt);
        }
    }
}
