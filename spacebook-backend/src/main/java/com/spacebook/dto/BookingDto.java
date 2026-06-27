package com.spacebook.dto;

import com.spacebook.domain.BookingStatus;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

/**
 * API representation of a booking, including pricing (in paise) and related space and guest details.
 */
public class BookingDto {
    private UUID id;
    private UUID spaceId;
    private LocalDate bookingDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private int durationHours;
    private int totalAmount;      // paise
    private int platformFee;      // paise
    private int hostPayout;       // paise
    private BookingStatus status;
    private String razorpayOrderId;
    private Boolean hasReview;
    private SpaceDto space;
    private UserDto guest;

    public BookingDto() {}

    public BookingDto(UUID id, UUID spaceId, LocalDate bookingDate, LocalTime startTime, LocalTime endTime, int durationHours, int totalAmount, int platformFee, int hostPayout, BookingStatus status, String razorpayOrderId, Boolean hasReview, SpaceDto space, UserDto guest) {
        this.id = id;
        this.spaceId = spaceId;
        this.bookingDate = bookingDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.durationHours = durationHours;
        this.totalAmount = totalAmount;
        this.platformFee = platformFee;
        this.hostPayout = hostPayout;
        this.status = status;
        this.razorpayOrderId = razorpayOrderId;
        this.hasReview = hasReview;
        this.space = space;
        this.guest = guest;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getSpaceId() { return spaceId; }
    public void setSpaceId(UUID spaceId) { this.spaceId = spaceId; }

    public LocalDate getBookingDate() { return bookingDate; }
    public void setBookingDate(LocalDate bookingDate) { this.bookingDate = bookingDate; }

    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }

    public LocalTime getEndTime() { return endTime; }
    public void setEndTime(LocalTime endTime) { this.endTime = endTime; }

    public int getDurationHours() { return durationHours; }
    public void setDurationHours(int durationHours) { this.durationHours = durationHours; }

    public int getTotalAmount() { return totalAmount; }
    public void setTotalAmount(int totalAmount) { this.totalAmount = totalAmount; }

    public int getPlatformFee() { return platformFee; }
    public void setPlatformFee(int platformFee) { this.platformFee = platformFee; }

    public int getHostPayout() { return hostPayout; }
    public void setHostPayout(int hostPayout) { this.hostPayout = hostPayout; }

    public BookingStatus getStatus() { return status; }
    public void setStatus(BookingStatus status) { this.status = status; }

    public String getRazorpayOrderId() { return razorpayOrderId; }
    public void setRazorpayOrderId(String razorpayOrderId) { this.razorpayOrderId = razorpayOrderId; }

    public Boolean getHasReview() { return hasReview; }
    public void setHasReview(Boolean hasReview) { this.hasReview = hasReview; }

    public SpaceDto getSpace() { return space; }
    public void setSpace(SpaceDto space) { this.space = space; }

    public UserDto getGuest() { return guest; }
    public void setGuest(UserDto guest) { this.guest = guest; }

    /** Creates a new builder for constructing {@link BookingDto} instances. */
    public static BookingDtoBuilder builder() {
        return new BookingDtoBuilder();
    }

    /** Fluent builder for {@link BookingDto} instances. */
    public static class BookingDtoBuilder {
        private UUID id;
        private UUID spaceId;
        private LocalDate bookingDate;
        private LocalTime startTime;
        private LocalTime endTime;
        private int durationHours;
        private int totalAmount;
        private int platformFee;
        private int hostPayout;
        private BookingStatus status;
        private String razorpayOrderId;
        private Boolean hasReview;
        private SpaceDto space;
        private UserDto guest;

        public BookingDtoBuilder id(UUID id) { this.id = id; return this; }
        public BookingDtoBuilder spaceId(UUID spaceId) { this.spaceId = spaceId; return this; }
        public BookingDtoBuilder bookingDate(LocalDate bookingDate) { this.bookingDate = bookingDate; return this; }
        public BookingDtoBuilder startTime(LocalTime startTime) { this.startTime = startTime; return this; }
        public BookingDtoBuilder endTime(LocalTime endTime) { this.endTime = endTime; return this; }
        public BookingDtoBuilder durationHours(int durationHours) { this.durationHours = durationHours; return this; }
        public BookingDtoBuilder totalAmount(int totalAmount) { this.totalAmount = totalAmount; return this; }
        public BookingDtoBuilder platformFee(int platformFee) { this.platformFee = platformFee; return this; }
        public BookingDtoBuilder hostPayout(int hostPayout) { this.hostPayout = hostPayout; return this; }
        public BookingDtoBuilder status(BookingStatus status) { this.status = status; return this; }
        public BookingDtoBuilder razorpayOrderId(String razorpayOrderId) { this.razorpayOrderId = razorpayOrderId; return this; }
        public BookingDtoBuilder hasReview(Boolean hasReview) { this.hasReview = hasReview; return this; }
        public BookingDtoBuilder space(SpaceDto space) { this.space = space; return this; }
        public BookingDtoBuilder guest(UserDto guest) { this.guest = guest; return this; }

        /** Builds a {@link BookingDto} from the configured values. */
        public BookingDto build() {
            return new BookingDto(id, spaceId, bookingDate, startTime, endTime, durationHours, totalAmount, platformFee, hostPayout, status, razorpayOrderId, hasReview, space, guest);
        }
    }
}
