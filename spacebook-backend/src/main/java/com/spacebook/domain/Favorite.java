package com.spacebook.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/**
 * A space saved to a guest's personal wishlist.
 */
@Entity
@Table(name = "favorites", indexes = {
    @Index(name = "idx_favorites_user_id", columnList = "user_id"),
    @Index(name = "idx_favorites_space_id", columnList = "space_id"),
}, uniqueConstraints = {
    @UniqueConstraint(name = "uk_favorites_user_space", columnNames = {"user_id", "space_id"})
})
public class Favorite {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "space_id", nullable = false)
    private Space space;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = Instant.now();
    }

    // Default Constructor
    public Favorite() {}

    // All-args Constructor
    public Favorite(UUID id, User user, Space space, Instant createdAt) {
        this.id = id;
        this.user = user;
        this.space = space;
        this.createdAt = createdAt;
    }

    // Getters and Setters
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public Space getSpace() { return space; }
    public void setSpace(Space space) { this.space = space; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    // Builder
    public static FavoriteBuilder builder() {
        return new FavoriteBuilder();
    }

    public static class FavoriteBuilder {
        private UUID id;
        private User user;
        private Space space;
        private Instant createdAt;

        public FavoriteBuilder id(UUID id) { this.id = id; return this; }
        public FavoriteBuilder user(User user) { this.user = user; return this; }
        public FavoriteBuilder space(Space space) { this.space = space; return this; }
        public FavoriteBuilder createdAt(Instant createdAt) { this.createdAt = createdAt; return this; }

        public Favorite build() {
            return new Favorite(id, user, space, createdAt);
        }
    }
}
