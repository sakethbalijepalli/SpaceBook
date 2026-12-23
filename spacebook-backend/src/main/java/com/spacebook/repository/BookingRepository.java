package com.spacebook.repository;

import com.spacebook.domain.Booking;
import com.spacebook.domain.BookingStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Data access for {@link Booking} entities, including overlap detection and locked lookups.
 */
@Repository
public interface BookingRepository extends JpaRepository<Booking, UUID> {

    /**
     * Finds a booking by its Razorpay order ID, acquiring a pessimistic write lock.
     *
     * <p>Used by webhook processing so the status check and confirmation happen atomically:
     * concurrent {@code payment.captured} deliveries for the same order are serialised and
     * cannot both observe {@code PENDING} and confirm twice.
     *
     * @param orderId the Razorpay order ID
     * @return the matching booking, if present
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.razorpayOrderId = :orderId")
    Optional<Booking> findByRazorpayOrderIdForUpdate(@Param("orderId") String orderId);

    /** Finds a booking by id with the same write lock, so checkout and the webhook cannot both confirm it. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.id = :id")
    Optional<Booking> findByIdForUpdate(@Param("id") UUID id);

    /**
 * Retrieves bookings for a guest ordered by creation time in descending order.
 *
 * @param guestId  the guest identifier
 * @return         a page of bookings for the specified guest, ordered by most recent first
 */
Page<Booking> findByGuestIdOrderByCreatedAtDesc(UUID guestId, Pageable pageable);

    /**
 * Retrieves bookings for a host ordered by creation time.
 *
 * @return a page of bookings for the specified host, sorted by {@code createdAt} in descending order
 */
Page<Booking> findBySpaceHostIdOrderByCreatedAtDesc(UUID hostId, Pageable pageable);

    /** Returns all bookings for the given space on the given date. */
    List<Booking> findBySpaceIdAndBookingDate(UUID spaceId, LocalDate date);

    /** Returns bookings for the given space and date whose status is in the supplied set. */
    List<Booking> findBySpaceIdAndBookingDateAndStatusIn(UUID spaceId, LocalDate date, List<BookingStatus> statuses);

    /**
     * Check for overlapping bookings on a given space/date.
     * A booking overlaps if its time range intersects with [startTime, endTime).
     */
    @Query("SELECT COUNT(b) > 0 FROM Booking b " +
           "WHERE b.space.id = :spaceId " +
           "AND b.bookingDate = :date " +
           "AND b.status NOT IN ('CANCELLED_GUEST', 'CANCELLED_HOST', 'CANCELLED_ADMIN', 'EXPIRED') " +
           "AND b.startTime < :endTime " +
           "AND b.endTime > :startTime")
    boolean hasOverlap(
        @Param("spaceId") UUID spaceId,
        @Param("date") LocalDate date,
        @Param("startTime") LocalTime startTime,
        @Param("endTime") LocalTime endTime
    );
}
