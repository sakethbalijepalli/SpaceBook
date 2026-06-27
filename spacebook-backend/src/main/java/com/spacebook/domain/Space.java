package com.spacebook.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * A rentable space listed by a host.
 * All monetary amounts are in paise (1 INR = 100 paise).
 */
@Entity
@Table(name = "spaces", indexes = {
    @Index(name = "idx_spaces_city", columnList = "city"),
    @Index(name = "idx_spaces_category", columnList = "category"),
    @Index(name = "idx_spaces_host_id", columnList = "host_id"),
    @Index(name = "idx_spaces_is_active", columnList = "is_active"),
    @Index(name = "idx_spaces_is_approved", columnList = "is_approved"),
})
public class Space {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "host_id", nullable = false)
    private User host;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 30)
    private SpaceCategory category;

    @Enumerated(EnumType.STRING)
    @Column(name = "city", nullable = false, length = 20)
    private City city;

    @Column(name = "address", nullable = false, length = 500)
    private String address;

    @Column(name = "latitude")
    private Double latitude;

    @Column(name = "longitude")
    private Double longitude;

    /**
     * Price per hour in paise (integer).
     * e.g., ₹1,500/hr = 150000 paise.
     */
    @Column(name = "price_per_hour", nullable = false)
    private int pricePerHour;

    @Column(name = "min_hours", nullable = false)
    private int minHours = 1;

    @Column(name = "max_capacity", nullable = false)
    private int maxCapacity;

    @Column(name = "cover_photo_url", length = 512)
    private String coverPhotoUrl;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "space_photos", joinColumns = @JoinColumn(name = "space_id"))
    @Column(name = "photo_url", length = 512)
    private List<String> photoUrls = new ArrayList<>();

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "space_amenities", joinColumns = @JoinColumn(name = "space_id"))
    @Column(name = "amenity", length = 100)
    private List<String> amenities = new ArrayList<>();

    @Column(name = "rules", columnDefinition = "TEXT")
    private String rules;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "is_approved", nullable = false)
    private boolean approved = false;

    @Column(name = "average_rating")
    private Double averageRating;

    @Column(name = "review_count", nullable = false)
    private int reviewCount = 0;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

    // Default Constructor
    public Space() {}

    // All-args Constructor
    public Space(UUID id, User host, String title, String description, SpaceCategory category, City city, String address, Double latitude, Double longitude, int pricePerHour, int minHours, int maxCapacity, String coverPhotoUrl, List<String> photoUrls, List<String> amenities, String rules, boolean active, boolean approved, Double averageRating, int reviewCount, Instant createdAt, Instant updatedAt) {
        this.id = id;
        this.host = host;
        this.title = title;
        this.description = description;
        this.category = category;
        this.city = city;
        this.address = address;
        this.latitude = latitude;
        this.longitude = longitude;
        this.pricePerHour = pricePerHour;
        this.minHours = minHours;
        this.maxCapacity = maxCapacity;
        this.coverPhotoUrl = coverPhotoUrl;
        this.photoUrls = photoUrls;
        this.amenities = amenities;
        this.rules = rules;
        this.active = active;
        this.approved = approved;
        this.averageRating = averageRating;
        this.reviewCount = reviewCount;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    // Getters and Setters
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public User getHost() { return host; }
    public void setHost(User host) { this.host = host; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public SpaceCategory getCategory() { return category; }
    public void setCategory(SpaceCategory category) { this.category = category; }

    public City getCity() { return city; }
    public void setCity(City city) { this.city = city; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }

    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }

    public int getPricePerHour() { return pricePerHour; }
    public void setPricePerHour(int pricePerHour) { this.pricePerHour = pricePerHour; }

    public int getMinHours() { return minHours; }
    public void setMinHours(int minHours) { this.minHours = minHours; }

    public int getMaxCapacity() { return maxCapacity; }
    public void setMaxCapacity(int maxCapacity) { this.maxCapacity = maxCapacity; }

    public String getCoverPhotoUrl() { return coverPhotoUrl; }
    public void setCoverPhotoUrl(String coverPhotoUrl) { this.coverPhotoUrl = coverPhotoUrl; }

    public List<String> getPhotoUrls() { return photoUrls; }
    public void setPhotoUrls(List<String> photoUrls) { this.photoUrls = photoUrls; }

    public List<String> getAmenities() { return amenities; }
    public void setAmenities(List<String> amenities) { this.amenities = amenities; }

    public String getRules() { return rules; }
    public void setRules(String rules) { this.rules = rules; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public boolean isApproved() { return approved; }
    public void setApproved(boolean approved) { this.approved = approved; }

    public Double getAverageRating() { return averageRating; }
    public void setAverageRating(Double averageRating) { this.averageRating = averageRating; }

    public int getReviewCount() { return reviewCount; }
    public void setReviewCount(int reviewCount) { this.reviewCount = reviewCount; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    // Builder
    public static SpaceBuilder builder() {
        return new SpaceBuilder();
    }

    public static class SpaceBuilder {
        private UUID id;
        private User host;
        private String title;
        private String description;
        private SpaceCategory category;
        private City city;
        private String address;
        private Double latitude;
        private Double longitude;
        private int pricePerHour;
        private int minHours = 1;
        private int maxCapacity;
        private String coverPhotoUrl;
        private List<String> photoUrls;
        private List<String> amenities;
        private String rules;
        private boolean active = true;
        private boolean approved = false;
        private Double averageRating;
        private int reviewCount;
        private Instant createdAt;
        private Instant updatedAt;

        public SpaceBuilder id(UUID id) { this.id = id; return this; }
        public SpaceBuilder host(User host) { this.host = host; return this; }
        public SpaceBuilder title(String title) { this.title = title; return this; }
        public SpaceBuilder description(String description) { this.description = description; return this; }
        public SpaceBuilder category(SpaceCategory category) { this.category = category; return this; }
        public SpaceBuilder city(City city) { this.city = city; return this; }
        public SpaceBuilder address(String address) { this.address = address; return this; }
        public SpaceBuilder latitude(Double latitude) { this.latitude = latitude; return this; }
        public SpaceBuilder longitude(Double longitude) { this.longitude = longitude; return this; }
        public SpaceBuilder pricePerHour(int pricePerHour) { this.pricePerHour = pricePerHour; return this; }
        public SpaceBuilder minHours(int minHours) { this.minHours = minHours; return this; }
        public SpaceBuilder maxCapacity(int maxCapacity) { this.maxCapacity = maxCapacity; return this; }
        public SpaceBuilder coverPhotoUrl(String coverPhotoUrl) { this.coverPhotoUrl = coverPhotoUrl; return this; }
        public SpaceBuilder photoUrls(List<String> photoUrls) { this.photoUrls = photoUrls; return this; }
        public SpaceBuilder amenities(List<String> amenities) { this.amenities = amenities; return this; }
        public SpaceBuilder rules(String rules) { this.rules = rules; return this; }
        public SpaceBuilder active(boolean active) { this.active = active; return this; }
        public SpaceBuilder approved(boolean approved) { this.approved = approved; return this; }
        public SpaceBuilder averageRating(Double averageRating) { this.averageRating = averageRating; return this; }
        public SpaceBuilder reviewCount(int reviewCount) { this.reviewCount = reviewCount; return this; }
        public SpaceBuilder createdAt(Instant createdAt) { this.createdAt = createdAt; return this; }
        public SpaceBuilder updatedAt(Instant updatedAt) { this.updatedAt = updatedAt; return this; }

        public Space build() {
            return new Space(id, host, title, description, category, city, address, latitude, longitude, pricePerHour, minHours, maxCapacity, coverPhotoUrl, photoUrls, amenities, rules, active, approved, averageRating, reviewCount, createdAt, updatedAt);
        }
    }
}
