package com.spacebook.dto;

import com.spacebook.domain.BookingStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

class BookingNotificationContextTest {

    // ── record construction ──────────────────────────────────────────────

    @Test
    void constructor_allFields_areAccessible() {
        LocalDate date = LocalDate.of(2026, 7, 15);
        LocalTime start = LocalTime.of(10, 0);
        LocalTime end = LocalTime.of(12, 0);

        BookingNotificationContext ctx = new BookingNotificationContext(
                "booking-id-001",
                "Rooftop Studio",
                "Arjun Sharma",
                "+919876543210",
                "arjun@example.com",
                "Kavitha Nair",
                "+919123456789",
                "kavitha@example.com",
                date,
                start,
                end,
                150000,
                BookingStatus.CONFIRMED
        );

        assertEquals("booking-id-001", ctx.bookingId());
        assertEquals("Rooftop Studio", ctx.spaceName());
        assertEquals("Arjun Sharma", ctx.guestName());
        assertEquals("+919876543210", ctx.guestPhone());
        assertEquals("arjun@example.com", ctx.guestEmail());
        assertEquals("Kavitha Nair", ctx.hostName());
        assertEquals("+919123456789", ctx.hostPhone());
        assertEquals("kavitha@example.com", ctx.hostEmail());
        assertEquals(date, ctx.bookingDate());
        assertEquals(start, ctx.startTime());
        assertEquals(end, ctx.endTime());
        assertEquals(150000, ctx.totalAmountPaise());
        assertEquals(BookingStatus.CONFIRMED, ctx.status());
    }

    @Test
    void equals_twoIdenticalContexts_areEqual() {
        LocalDate date = LocalDate.of(2026, 8, 1);
        LocalTime start = LocalTime.of(9, 0);
        LocalTime end = LocalTime.of(11, 0);

        BookingNotificationContext ctx1 = new BookingNotificationContext(
                "b1", "Studio", "Guest", "+91000", "g@x.com",
                "Host", "+91001", "h@x.com",
                date, start, end, 100000, BookingStatus.PENDING);

        BookingNotificationContext ctx2 = new BookingNotificationContext(
                "b1", "Studio", "Guest", "+91000", "g@x.com",
                "Host", "+91001", "h@x.com",
                date, start, end, 100000, BookingStatus.PENDING);

        assertEquals(ctx1, ctx2, "Two contexts with the same data must be equal (record semantics)");
    }

    @Test
    void nullGuestEmail_storedAsNull() {
        BookingNotificationContext ctx = new BookingNotificationContext(
                "b1", "Studio", "Guest", "+91000", null,
                "Host", "+91001", "host@x.com",
                LocalDate.now(), LocalTime.NOON, LocalTime.NOON.plusHours(1),
                50000, BookingStatus.CANCELLED_GUEST);

        assertNull(ctx.guestEmail(), "Null guest email must be preserved");
    }

    @Test
    void nullHostEmail_storedAsNull() {
        BookingNotificationContext ctx = new BookingNotificationContext(
                "b1", "Studio", "Guest", "+91000", "guest@x.com",
                "Host", "+91001", null,
                LocalDate.now(), LocalTime.NOON, LocalTime.NOON.plusHours(1),
                50000, BookingStatus.CANCELLED_HOST);

        assertNull(ctx.hostEmail(), "Null host email must be preserved");
    }

    @Test
    void totalAmountPaise_isStoredAsIs() {
        BookingNotificationContext ctx = new BookingNotificationContext(
                "b1", "Studio", "Guest", "+91000", "g@x.com",
                "Host", "+91001", "h@x.com",
                LocalDate.now(), LocalTime.of(14, 0), LocalTime.of(16, 0),
                300000, BookingStatus.CONFIRMED);

        // 300000 paise = ₹3000; stored verbatim in paise
        assertEquals(300000, ctx.totalAmountPaise());
    }

    @Test
    void status_cancelledGuest_matchesEnum() {
        BookingNotificationContext ctx = new BookingNotificationContext(
                "b1", "Studio", "Guest", "+91000", null,
                "Host", "+91001", null,
                LocalDate.now(), LocalTime.of(10, 0), LocalTime.of(11, 0),
                100000, BookingStatus.CANCELLED_GUEST);

        assertEquals(BookingStatus.CANCELLED_GUEST, ctx.status());
    }

    @Test
    void status_cancelledHost_matchesEnum() {
        BookingNotificationContext ctx = new BookingNotificationContext(
                "b1", "Studio", "Guest", "+91000", null,
                "Host", "+91001", null,
                LocalDate.now(), LocalTime.of(10, 0), LocalTime.of(11, 0),
                100000, BookingStatus.CANCELLED_HOST);

        assertEquals(BookingStatus.CANCELLED_HOST, ctx.status());
    }
}