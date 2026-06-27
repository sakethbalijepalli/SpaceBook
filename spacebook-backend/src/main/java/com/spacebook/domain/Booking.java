package com.spacebook.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

/**
 * A booking for a space by a guest.
 * All monetary amounts are in paise (1 INR = 100 paise).
 *
 * Overlap prevention: Use a database-level exclusion constraint
 * on (space_id, date, start_time, end_time) to prevent double-bookings.
 */
@Entity
@Table(name = "bookings",
    uniqueConstraints = @UniqueConstraint(name = "uq_bookings_razorpay_order_id", columnNames = "razorpay_order_id"),
    indexes = {
    @Index(name = "idx_bookings_guest_id", columnList = "guest_id"),
    @Index(name = "idx_bookings_space_id", columnList = "space_id"),
    @Index(name = "idx_bookings_status", columnList = "status"),
    @Index(name = "idx_bookings_date", columnList = "booking_date"),
})
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "guest_id", nullable = false)
    private User guest;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "space_id", nullable = false)
    private Space space;

    @Column(name = "booking_date", nullable = false)
    private LocalDate bookingDate;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(name = "duration_hours", nullable = false)
    private int durationHours;

    /** Total amount charged to guest in paise (includes platform fee). */
    @Column(name = "total_amount", nullable = false)
    private int totalAmount;

    /** Platform fee in paise. */
    @Column(name = "platform_fee", nullable = false)
    private int platformFee;

    /** Amount paid out to host in paise (totalAmount - platformFee). */
    @Column(name = "host_payout", nullable = false)
    private int hostPayout;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private BookingStatus status = BookingStatus.PENDING;

    @Column(name = "razorpay_order_id", length = 100)
    private String razorpayOrderId;

    @Column(name = "razorpay_payment_id", length = 100)
    private String razorpayPaymentId;

    @Column(name = "cancellation_reason", length = 500)
    private String cancellationReason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    /** Sets the creation and update timestamps before the entity is first persisted. */
    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    /** Refreshes the update timestamp before the entity is updated. */
    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

    // Default Constructor
    public Booking() {}

    // All-args Constructor
    public Booking(UUID id, User guest, Space space, LocalDate bookingDate, LocalTime startTime, LocalTime endTime, int durationHours, int totalAmount, int platformFee, int hostPayout, BookingStatus status, String razorpayOrderId, String razorpayPaymentId, String cancellationReason, Instant createdAt, Instant updatedAt) {
        this.id = id;
        this.guest = guest;
        this.space = space;
        this.bookingDate = bookingDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.durationHours = durationHours;
        this.totalAmount = totalAmount;
        this.platformFee = platformFee;
        this.hostPayout = hostPayout;
        this.status = status;
        this.razorpayOrderId = razorpayOrderId;
        this.razorpayPaymentId = razorpayPaymentId;
        this.cancellationReason = cancellationReason;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    // Getters and Setters
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public User getGuest() { return guest; }
    public void setGuest(User guest) { this.guest = guest; }

    public Space getSpace() { return space; }
    public void setSpace(Space space) { this.space = space; }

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

    public String getRazorpayPaymentId() { return razorpayPaymentId; }
    public void setRazorpayPaymentId(String razorpayPaymentId) { this.razorpayPaymentId = razorpayPaymentId; }

    public String getCancellationReason() { return cancellationReason; }
    public void setCancellationReason(String cancellationReason) { this.cancellationReason = cancellationReason; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    // Builder
    /** Creates a new builder for constructing {@link Booking} instances. */
    public static BookingBuilder builder() {
        return new BookingBuilder();
    }

    /** Fluent builder for {@link Booking} instances. */
    public static class BookingBuilder {
        private UUID id;
        private User guest;
        private Space space;
        private LocalDate bookingDate;
        private LocalTime startTime;
        private LocalTime endTime;
        private int durationHours;
        private int totalAmount;
        private int platformFee;
        private int hostPayout;
        private BookingStatus status = BookingStatus.PENDING;
        private String razorpayOrderId;
        private String razorpayPaymentId;
        private String cancellationReason;
        private Instant createdAt;
        private Instant updatedAt;

        public BookingBuilder id(UUID id) { this.id = id; return this; }
        public BookingBuilder guest(User guest) { this.guest = guest; return this; }
        public BookingBuilder space(Space space) { this.space = space; return this; }
        public BookingBuilder bookingDate(LocalDate bookingDate) { this.bookingDate = bookingDate; return this; }
        public BookingBuilder startTime(LocalTime startTime) { this.startTime = startTime; return this; }
        public BookingBuilder endTime(LocalTime endTime) { this.endTime = endTime; return this; }
        public BookingBuilder durationHours(int durationHours) { this.durationHours = durationHours; return this; }
        public BookingBuilder totalAmount(int totalAmount) { this.totalAmount = totalAmount; return this; }
        public BookingBuilder platformFee(int platformFee) { this.platformFee = platformFee; return this; }
        public BookingBuilder hostPayout(int hostPayout) { this.hostPayout = hostPayout; return this; }
        public BookingBuilder status(BookingStatus status) { this.status = status; return this; }
        public BookingBuilder razorpayOrderId(String razorpayOrderId) { this.razorpayOrderId = razorpayOrderId; return this; }
        public BookingBuilder razorpayPaymentId(String razorpayPaymentId) { this.razorpayPaymentId = razorpayPaymentId; return this; }
        public BookingBuilder cancellationReason(String cancellationReason) { this.cancellationReason = cancellationReason; return this; }
        public BookingBuilder createdAt(Instant createdAt) { this.createdAt = createdAt; return this; }
        public BookingBuilder updatedAt(Instant updatedAt) { this.updatedAt = updatedAt; return this; }

        /** Builds a {@link Booking} from the configured values. */
        public Booking build() {
            return new Booking(id, guest, space, bookingDate, startTime, endTime, durationHours, totalAmount, platformFee, hostPayout, status, razorpayOrderId, razorpayPaymentId, cancellationReason, createdAt, updatedAt);
        }
    }
}
