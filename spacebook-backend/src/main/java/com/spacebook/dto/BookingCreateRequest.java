package com.spacebook.dto;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;

public class BookingCreateRequest {
    @NotNull(message = "Space ID is required")
    private UUID spaceId;

    @NotNull(message = "Start time is required")
    private Instant startTime;

    @NotNull(message = "End time is required")
    private Instant endTime;

    private int durationHours;

    public BookingCreateRequest() {}

    public BookingCreateRequest(UUID spaceId, Instant startTime, Instant endTime, int durationHours) {
        this.spaceId = spaceId;
        this.startTime = startTime;
        this.endTime = endTime;
        this.durationHours = durationHours;
    }

    public UUID getSpaceId() { return spaceId; }
    public void setSpaceId(UUID spaceId) { this.spaceId = spaceId; }

    public Instant getStartTime() { return startTime; }
    public void setStartTime(Instant startTime) { this.startTime = startTime; }

    public Instant getEndTime() { return endTime; }
    public void setEndTime(Instant endTime) { this.endTime = endTime; }

    public int getDurationHours() { return durationHours; }
    public void setDurationHours(int durationHours) { this.durationHours = durationHours; }

    public static BookingCreateRequestBuilder builder() {
        return new BookingCreateRequestBuilder();
    }

    public static class BookingCreateRequestBuilder {
        private UUID spaceId;
        private Instant startTime;
        private Instant endTime;
        private int durationHours;

        public BookingCreateRequestBuilder spaceId(UUID spaceId) { this.spaceId = spaceId; return this; }
        public BookingCreateRequestBuilder startTime(Instant startTime) { this.startTime = startTime; return this; }
        public BookingCreateRequestBuilder endTime(Instant endTime) { this.endTime = endTime; return this; }
        public BookingCreateRequestBuilder durationHours(int durationHours) { this.durationHours = durationHours; return this; }

        public BookingCreateRequest build() {
            return new BookingCreateRequest(spaceId, startTime, endTime, durationHours);
        }
    }
}
