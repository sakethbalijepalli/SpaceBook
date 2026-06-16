package com.spacebook.domain;

import jakarta.persistence.*;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.UUID;

/**
 * Weekly recurring availability window for a space.
 * Each row represents one day's open window.
 */
@Entity
@Table(name = "availability_windows", indexes = {
    @Index(name = "idx_avail_space_id", columnList = "space_id"),
})
public class AvailabilityWindow {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "space_id", nullable = false)
    private Space space;

    @Enumerated(EnumType.STRING)
    @Column(name = "day_of_week", nullable = false, length = 10)
    private DayOfWeek dayOfWeek;

    @Column(name = "open_time", nullable = false)
    private LocalTime openTime;

    @Column(name = "close_time", nullable = false)
    private LocalTime closeTime;

    // Default Constructor
    public AvailabilityWindow() {}

    // All-args Constructor
    public AvailabilityWindow(UUID id, Space space, DayOfWeek dayOfWeek, LocalTime openTime, LocalTime closeTime) {
        this.id = id;
        this.space = space;
        this.dayOfWeek = dayOfWeek;
        this.openTime = openTime;
        this.closeTime = closeTime;
    }

    // Getters and Setters
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public Space getSpace() { return space; }
    public void setSpace(Space space) { this.space = space; }

    public DayOfWeek getDayOfWeek() { return dayOfWeek; }
    public void setDayOfWeek(DayOfWeek dayOfWeek) { this.dayOfWeek = dayOfWeek; }

    public LocalTime getOpenTime() { return openTime; }
    public void setOpenTime(LocalTime openTime) { this.openTime = openTime; }

    public LocalTime getCloseTime() { return closeTime; }
    public void setCloseTime(LocalTime closeTime) { this.closeTime = closeTime; }

    // Builder
    public static AvailabilityWindowBuilder builder() {
        return new AvailabilityWindowBuilder();
    }

    public static class AvailabilityWindowBuilder {
        private UUID id;
        private Space space;
        private DayOfWeek dayOfWeek;
        private LocalTime openTime;
        private LocalTime closeTime;

        public AvailabilityWindowBuilder id(UUID id) { this.id = id; return this; }
        public AvailabilityWindowBuilder space(Space space) { this.space = space; return this; }
        public AvailabilityWindowBuilder dayOfWeek(DayOfWeek dayOfWeek) { this.dayOfWeek = dayOfWeek; return this; }
        public AvailabilityWindowBuilder openTime(LocalTime openTime) { this.openTime = openTime; return this; }
        public AvailabilityWindowBuilder closeTime(LocalTime closeTime) { this.closeTime = closeTime; return this; }

        public AvailabilityWindow build() {
            return new AvailabilityWindow(id, space, dayOfWeek, openTime, closeTime);
        }
    }
}
