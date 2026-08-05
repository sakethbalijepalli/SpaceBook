package com.spacebook.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public class AddFavoriteRequest {
    @NotNull(message = "Space ID is required")
    private UUID spaceId;

    public AddFavoriteRequest() {}

    public AddFavoriteRequest(UUID spaceId) {
        this.spaceId = spaceId;
    }

    public UUID getSpaceId() { return spaceId; }
    public void setSpaceId(UUID spaceId) { this.spaceId = spaceId; }

    public static AddFavoriteRequestBuilder builder() {
        return new AddFavoriteRequestBuilder();
    }

    public static class AddFavoriteRequestBuilder {
        private UUID spaceId;

        public AddFavoriteRequestBuilder spaceId(UUID spaceId) { this.spaceId = spaceId; return this; }

        public AddFavoriteRequest build() {
            return new AddFavoriteRequest(spaceId);
        }
    }
}
