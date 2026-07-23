package com.spacebook.dto;

import java.time.Instant;
import java.util.UUID;

public class FavoriteDto {
    private UUID id;
    private UUID spaceId;
    private SpaceDto space;
    private Instant createdAt;

    public FavoriteDto() {}

    public FavoriteDto(UUID id, UUID spaceId, SpaceDto space, Instant createdAt) {
        this.id = id;
        this.spaceId = spaceId;
        this.space = space;
        this.createdAt = createdAt;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getSpaceId() { return spaceId; }
    public void setSpaceId(UUID spaceId) { this.spaceId = spaceId; }

    public SpaceDto getSpace() { return space; }
    public void setSpace(SpaceDto space) { this.space = space; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public static FavoriteDtoBuilder builder() {
        return new FavoriteDtoBuilder();
    }

    public static class FavoriteDtoBuilder {
        private UUID id;
        private UUID spaceId;
        private SpaceDto space;
        private Instant createdAt;

        public FavoriteDtoBuilder id(UUID id) { this.id = id; return this; }
        public FavoriteDtoBuilder spaceId(UUID spaceId) { this.spaceId = spaceId; return this; }
        public FavoriteDtoBuilder space(SpaceDto space) { this.space = space; return this; }
        public FavoriteDtoBuilder createdAt(Instant createdAt) { this.createdAt = createdAt; return this; }

        public FavoriteDto build() {
            return new FavoriteDto(id, spaceId, space, createdAt);
        }
    }
}
