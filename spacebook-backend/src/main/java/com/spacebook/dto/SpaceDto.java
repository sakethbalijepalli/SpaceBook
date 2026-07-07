package com.spacebook.dto;

import com.spacebook.domain.City;
import com.spacebook.domain.SpaceCategory;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public class SpaceDto {

    /** Maximum number of media items (images + videos, combined) allowed per listing. */
    public static final int MAX_PHOTOS = 15;

    private UUID id;
    private String title;
    private String description;
    private SpaceCategory category;
    private City city;
    private String address;
    private Double latitude;
    private Double longitude;
    private int pricePerHour;   // paise
    private int minHours;
    private int maxCapacity;
    private String coverPhotoUrl;
    @Size(max = MAX_PHOTOS, message = "A listing can have at most 15 photos or videos")
    private List<SpacePhotoDto> photos;
    private List<AvailabilityWindowDto> availabilityWindows;
    private List<String> amenities;
    private String rules;
    private boolean active;
    private boolean approved;
    private Double averageRating;
    private int reviewCount;
    private UserDto host;

    public SpaceDto() {}

    public SpaceDto(UUID id, String title, String description, SpaceCategory category, City city, String address, Double latitude, Double longitude, int pricePerHour, int minHours, int maxCapacity, String coverPhotoUrl, List<SpacePhotoDto> photos, List<AvailabilityWindowDto> availabilityWindows, List<String> amenities, String rules, boolean active, boolean approved, Double averageRating, int reviewCount, UserDto host) {
        this.id = id;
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
        this.photos = photos;
        this.availabilityWindows = availabilityWindows;
        this.amenities = amenities;
        this.rules = rules;
        this.active = active;
        this.approved = approved;
        this.averageRating = averageRating;
        this.reviewCount = reviewCount;
        this.host = host;
    }

    // Getters and Setters
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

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

    public List<SpacePhotoDto> getPhotos() { return photos; }
    public void setPhotos(List<SpacePhotoDto> photos) { this.photos = photos; }

    public List<AvailabilityWindowDto> getAvailabilityWindows() { return availabilityWindows; }
    public void setAvailabilityWindows(List<AvailabilityWindowDto> availabilityWindows) { this.availabilityWindows = availabilityWindows; }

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

    public UserDto getHost() { return host; }
    public void setHost(UserDto host) { this.host = host; }

    // Builder
    public static SpaceDtoBuilder builder() {
        return new SpaceDtoBuilder();
    }

    public static class SpaceDtoBuilder {
        private UUID id;
        private String title;
        private String description;
        private SpaceCategory category;
        private City city;
        private String address;
        private Double latitude;
        private Double longitude;
        private int pricePerHour;
        private int minHours;
        private int maxCapacity;
        private String coverPhotoUrl;
        private List<SpacePhotoDto> photos;
        private List<AvailabilityWindowDto> availabilityWindows;
        private List<String> amenities;
        private String rules;
        private boolean active;
        private boolean approved;
        private Double averageRating;
        private int reviewCount;
        private UserDto host;

        public SpaceDtoBuilder id(UUID id) { this.id = id; return this; }
        public SpaceDtoBuilder title(String title) { this.title = title; return this; }
        public SpaceDtoBuilder description(String description) { this.description = description; return this; }
        public SpaceDtoBuilder category(SpaceCategory category) { this.category = category; return this; }
        public SpaceDtoBuilder city(City city) { this.city = city; return this; }
        public SpaceDtoBuilder address(String address) { this.address = address; return this; }
        public SpaceDtoBuilder latitude(Double latitude) { this.latitude = latitude; return this; }
        public SpaceDtoBuilder longitude(Double longitude) { this.longitude = longitude; return this; }
        public SpaceDtoBuilder pricePerHour(int pricePerHour) { this.pricePerHour = pricePerHour; return this; }
        public SpaceDtoBuilder minHours(int minHours) { this.minHours = minHours; return this; }
        public SpaceDtoBuilder maxCapacity(int maxCapacity) { this.maxCapacity = maxCapacity; return this; }
        public SpaceDtoBuilder coverPhotoUrl(String coverPhotoUrl) { this.coverPhotoUrl = coverPhotoUrl; return this; }
        public SpaceDtoBuilder photos(List<SpacePhotoDto> photos) { this.photos = photos; return this; }
        public SpaceDtoBuilder availabilityWindows(List<AvailabilityWindowDto> availabilityWindows) { this.availabilityWindows = availabilityWindows; return this; }
        public SpaceDtoBuilder amenities(List<String> amenities) { this.amenities = amenities; return this; }
        public SpaceDtoBuilder rules(String rules) { this.rules = rules; return this; }
        public SpaceDtoBuilder active(boolean active) { this.active = active; return this; }
        public SpaceDtoBuilder approved(boolean approved) { this.approved = approved; return this; }
        public SpaceDtoBuilder averageRating(Double averageRating) { this.averageRating = averageRating; return this; }
        public SpaceDtoBuilder reviewCount(int reviewCount) { this.reviewCount = reviewCount; return this; }
        public SpaceDtoBuilder host(UserDto host) { this.host = host; return this; }

        public SpaceDto build() {
            return new SpaceDto(id, title, description, category, city, address, latitude, longitude, pricePerHour, minHours, maxCapacity, coverPhotoUrl, photos, availabilityWindows, amenities, rules, active, approved, averageRating, reviewCount, host);
        }
    }

    public static class SpacePhotoDto {
        private String id;
        private String spaceId;
        private String url;
        private boolean isCover;
        private int sortOrder;

        public SpacePhotoDto() {}

        public SpacePhotoDto(String id, String spaceId, String url, boolean isCover, int sortOrder) {
            this.id = id;
            this.spaceId = spaceId;
            this.url = url;
            this.isCover = isCover;
            this.sortOrder = sortOrder;
        }

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }

        public String getSpaceId() { return spaceId; }
        public void setSpaceId(String spaceId) { this.spaceId = spaceId; }

        public String getUrl() { return url; }
        public void setUrl(String url) { this.url = url; }

        public boolean isIsCover() { return isCover; } // Wait, for Jackson compatibility we can use isCover() and setCover() or standard getter!
        public boolean isCover() { return isCover; }
        public void setCover(boolean isCover) { this.isCover = isCover; }

        public int getSortOrder() { return sortOrder; }
        public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }

        public static SpacePhotoDtoBuilder builder() {
            return new SpacePhotoDtoBuilder();
        }

        public static class SpacePhotoDtoBuilder {
            private String id;
            private String spaceId;
            private String url;
            private boolean isCover;
            private int sortOrder;

            public SpacePhotoDtoBuilder id(String id) { this.id = id; return this; }
            public SpacePhotoDtoBuilder spaceId(String spaceId) { this.spaceId = spaceId; return this; }
            public SpacePhotoDtoBuilder url(String url) { this.url = url; return this; }
            public SpacePhotoDtoBuilder isCover(boolean isCover) { this.isCover = isCover; return this; }
            public SpacePhotoDtoBuilder sortOrder(int sortOrder) { this.sortOrder = sortOrder; return this; }

            public SpacePhotoDto build() {
                return new SpacePhotoDto(id, spaceId, url, isCover, sortOrder);
            }
        }
    }

    public static class AvailabilityWindowDto {
        private UUID id;
        private UUID spaceId;
        private int dayOfWeek;
        private String openTime;
        private String closeTime;

        public AvailabilityWindowDto() {}

        public AvailabilityWindowDto(UUID id, UUID spaceId, int dayOfWeek, String openTime, String closeTime) {
            this.id = id;
            this.spaceId = spaceId;
            this.dayOfWeek = dayOfWeek;
            this.openTime = openTime;
            this.closeTime = closeTime;
        }

        public UUID getId() { return id; }
        public void setId(UUID id) { this.id = id; }

        public UUID getSpaceId() { return spaceId; }
        public void setSpaceId(UUID spaceId) { this.spaceId = spaceId; }

        public int getDayOfWeek() { return dayOfWeek; }
        public void setDayOfWeek(int dayOfWeek) { this.dayOfWeek = dayOfWeek; }

        public String getOpenTime() { return openTime; }
        public void setOpenTime(String openTime) { this.openTime = openTime; }

        public String getCloseTime() { return closeTime; }
        public void setCloseTime(String closeTime) { this.closeTime = closeTime; }

        public static AvailabilityWindowDtoBuilder builder() {
            return new AvailabilityWindowDtoBuilder();
        }

        public static class AvailabilityWindowDtoBuilder {
            private UUID id;
            private UUID spaceId;
            private int dayOfWeek;
            private String openTime;
            private String closeTime;

            public AvailabilityWindowDtoBuilder id(UUID id) { this.id = id; return this; }
            public AvailabilityWindowDtoBuilder spaceId(UUID spaceId) { this.spaceId = spaceId; return this; }
            public AvailabilityWindowDtoBuilder dayOfWeek(int dayOfWeek) { this.dayOfWeek = dayOfWeek; return this; }
            public AvailabilityWindowDtoBuilder openTime(String openTime) { this.openTime = openTime; return this; }
            public AvailabilityWindowDtoBuilder closeTime(String closeTime) { this.closeTime = closeTime; return this; }

            public AvailabilityWindowDto build() {
                return new AvailabilityWindowDto(id, spaceId, dayOfWeek, openTime, closeTime);
            }
        }
    }
}
