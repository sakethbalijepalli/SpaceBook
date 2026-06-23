package com.spacebook.repository;

import com.spacebook.domain.Booking;
import com.spacebook.domain.BookingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface BookingRepository extends JpaRepository<Booking, UUID> {

    Optional<Booking> findByRazorpayOrderId(String razorpayOrderId);

    Page<Booking> findByGuestIdOrderByCreatedAtDesc(UUID guestId, Pageable pageable);

    Page<Booking> findBySpaceHostIdOrderByCreatedAtDesc(UUID hostId, Pageable pageable);

    List<Booking> findBySpaceIdAndBookingDate(UUID spaceId, LocalDate date);

    List<Booking> findBySpaceIdAndBookingDateAndStatusIn(UUID spaceId, LocalDate date, List<BookingStatus> statuses);

    /**
     * Check for overlapping bookings on a given space/date.
     * A booking overlaps if its time range intersects with [startTime, endTime).
     */
    @Query("SELECT COUNT(b) > 0 FROM Booking b " +
           "WHERE b.space.id = :spaceId " +
           "AND b.bookingDate = :date " +
           "AND b.status NOT IN ('CANCELLED_GUEST', 'CANCELLED_HOST', 'EXPIRED') " +
           "AND b.startTime < :endTime " +
           "AND b.endTime > :startTime")
    boolean hasOverlap(
        @Param("spaceId") UUID spaceId,
        @Param("date") LocalDate date,
        @Param("startTime") LocalTime startTime,
        @Param("endTime") LocalTime endTime
    );
}
