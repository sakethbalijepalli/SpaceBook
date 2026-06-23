package com.spacebook.dto;

import com.spacebook.domain.BookingStatus;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Plain data extracted from a Booking (and its lazy associations) while the JPA session is still open.
 * Passed to @Async notification methods so they never cross a Hibernate session boundary.
 */
public record BookingNotificationContext(
        String bookingId,
        String spaceName,
        String guestName,
        String guestPhone,
        String guestEmail,
        String hostName,
        String hostPhone,
        String hostEmail,
        LocalDate bookingDate,
        LocalTime startTime,
        LocalTime endTime,
        int totalAmountPaise,
        BookingStatus status
) {}
