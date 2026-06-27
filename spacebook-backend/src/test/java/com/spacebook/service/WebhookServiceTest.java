package com.spacebook.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.spacebook.domain.Booking;
import com.spacebook.domain.BookingStatus;
import com.spacebook.domain.Space;
import com.spacebook.domain.User;
import com.spacebook.dto.BookingNotificationContext;
import com.spacebook.repository.BookingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WebhookServiceTest {

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private NotificationService notificationService;

    private WebhookService webhookService;

    private static final String SECRET = "test-webhook-secret";

    @BeforeEach
    void setUp() {
        webhookService = new WebhookService(bookingRepository, new ObjectMapper(), notificationService, SECRET);
    }

    private String hmac(String body) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
    }

    // ─── Signature verification ──────────────────────────────────────────

    @Test
    void verifySignature_validHmac_returnsTrue() throws Exception {
        String body = "{\"event\":\"payment.captured\"}";
        assertTrue(webhookService.verifySignature(body.getBytes(StandardCharsets.UTF_8), hmac(body)));
    }

    @Test
    void verifySignature_wrongSignature_returnsFalse() {
        assertFalse(webhookService.verifySignature("body".getBytes(StandardCharsets.UTF_8), "bad-signature"));
    }

    @Test
    void verifySignature_emptySecret_returnsFalse() {
        WebhookService noSecret = new WebhookService(bookingRepository, new ObjectMapper(), notificationService, "");
        assertFalse(noSecret.verifySignature("body".getBytes(StandardCharsets.UTF_8), "anything"));
    }

    // ─── Payload processing ──────────────────────────────────────────────

    private static final String CAPTURED_TEMPLATE = """
            {
              "event": "payment.captured",
              "payload": {
                "payment": {
                  "entity": {
                    "id": "%s",
                    "order_id": "%s",
                    "amount": 500000,
                    "status": "captured",
                    "currency": "INR"
                  }
                }
              }
            }
            """;

    /** Builds a Booking mock with enough state for processPayload to extract a notification context. */
    private Booking buildFullBooking(String orderId, BookingStatus status) {
        User guest = mock(User.class);
        when(guest.getFullName()).thenReturn("Test Guest");
        when(guest.getPhone()).thenReturn("+919876543210");
        when(guest.getEmail()).thenReturn("guest@test.com");

        User host = mock(User.class);
        when(host.getFullName()).thenReturn("Test Host");
        when(host.getPhone()).thenReturn("+919000000000");
        when(host.getEmail()).thenReturn("host@test.com");

        Space space = mock(Space.class);
        when(space.getTitle()).thenReturn("Test Studio");
        when(space.getHost()).thenReturn(host);

        Booking booking = mock(Booking.class);
        when(booking.getId()).thenReturn(UUID.randomUUID());
        when(booking.getStatus()).thenReturn(status);
        when(booking.getGuest()).thenReturn(guest);
        when(booking.getSpace()).thenReturn(space);
        when(booking.getBookingDate()).thenReturn(LocalDate.of(2026, 7, 1));
        when(booking.getStartTime()).thenReturn(LocalTime.of(10, 0));
        when(booking.getEndTime()).thenReturn(LocalTime.of(12, 0));
        when(booking.getTotalAmount()).thenReturn(500000);
        return booking;
    }

    @Test
    void processPayload_paymentCaptured_confirmsBookingAndNotifies() {
        String orderId  = "order_test123";
        String paymentId = "pay_test456";
        Booking booking = buildFullBooking(orderId, BookingStatus.PENDING);

        when(bookingRepository.findByRazorpayOrderIdForUpdate(orderId)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(any(Booking.class))).thenReturn(booking);

        byte[] body = CAPTURED_TEMPLATE.formatted(paymentId, orderId).getBytes(StandardCharsets.UTF_8);
        webhookService.processPayload(body);

        verify(booking).setStatus(BookingStatus.CONFIRMED);
        verify(booking).setRazorpayPaymentId(paymentId);
        verify(bookingRepository).save(booking);

        ArgumentCaptor<BookingNotificationContext> ctxCaptor =
                ArgumentCaptor.forClass(BookingNotificationContext.class);
        verify(notificationService).notifyBookingConfirmed(ctxCaptor.capture());
        BookingNotificationContext ctx = ctxCaptor.getValue();
        assertEquals("Test Studio", ctx.spaceName());
        assertEquals("Test Guest", ctx.guestName());
        assertEquals(BookingStatus.CONFIRMED, ctx.status());
    }

    @Test
    void processPayload_alreadyConfirmed_isIdempotent() {
        String orderId = "order_already";
        Booking booking = Booking.builder()
                .id(UUID.randomUUID())
                .razorpayOrderId(orderId)
                .status(BookingStatus.CONFIRMED)
                .build();

        when(bookingRepository.findByRazorpayOrderIdForUpdate(orderId)).thenReturn(Optional.of(booking));

        byte[] body = CAPTURED_TEMPLATE.formatted("pay_new", orderId).getBytes(StandardCharsets.UTF_8);
        webhookService.processPayload(body);

        verify(bookingRepository, never()).save(any());
        verify(notificationService, never()).notifyBookingConfirmed(any());
    }

    @Test
    void processPayload_orderNotFound_doesNotThrow() {
        when(bookingRepository.findByRazorpayOrderIdForUpdate("order_nonexistent")).thenReturn(Optional.empty());

        byte[] body = CAPTURED_TEMPLATE.formatted("pay_x", "order_nonexistent").getBytes(StandardCharsets.UTF_8);
        assertDoesNotThrow(() -> webhookService.processPayload(body));
        verify(bookingRepository, never()).save(any());
        verify(notificationService, never()).notifyBookingConfirmed(any());
    }

    @Test
    void processPayload_nonCaptureEvent_ignored() {
        String payload = """
                {
                  "event": "payment.failed",
                  "payload": {
                    "payment": {
                      "entity": {
                        "id": "pay_x",
                        "order_id": "order_x",
                        "amount": 100000,
                        "status": "failed",
                        "currency": "INR"
                      }
                    }
                  }
                }
                """;

        webhookService.processPayload(payload.getBytes(StandardCharsets.UTF_8));

        verify(bookingRepository, never()).findByRazorpayOrderIdForUpdate(any());
        verify(bookingRepository, never()).save(any());
        verify(notificationService, never()).notifyBookingConfirmed(any());
    }

    @Test
    void processPayload_malformedJson_doesNotThrow() {
        assertDoesNotThrow(() ->
                webhookService.processPayload("{not valid json".getBytes(StandardCharsets.UTF_8)));
        verify(bookingRepository, never()).save(any());
        verify(notificationService, never()).notifyBookingConfirmed(any());
    }

    @Test
    void processPayload_missingEntity_doesNotThrow() {
        String payload = """
                {"event":"payment.captured","payload":{"payment":{}}}
                """;
        assertDoesNotThrow(() ->
                webhookService.processPayload(payload.getBytes(StandardCharsets.UTF_8)));
        verify(bookingRepository, never()).findByRazorpayOrderIdForUpdate(any());
    }

    @Test
    void processPayload_amountMismatch_doesNotConfirm() {
        String orderId = "order_mismatch";
        // Minimal mock — only stubs fields accessed before the early return at the amount check
        Booking booking = mock(Booking.class);
        when(booking.getId()).thenReturn(UUID.randomUUID());
        when(booking.getStatus()).thenReturn(BookingStatus.PENDING);
        when(booking.getTotalAmount()).thenReturn(500000); // booking expects 500000 paise

        String payload = """
                {
                  "event": "payment.captured",
                  "payload": {
                    "payment": {
                      "entity": {
                        "id": "pay_mismatch",
                        "order_id": "%s",
                        "amount": 100000,
                        "status": "captured",
                        "currency": "INR"
                      }
                    }
                  }
                }
                """.formatted(orderId);

        when(bookingRepository.findByRazorpayOrderIdForUpdate(orderId)).thenReturn(Optional.of(booking));

        webhookService.processPayload(payload.getBytes(StandardCharsets.UTF_8));

        verify(bookingRepository, never()).save(any());
        verify(notificationService, never()).notifyBookingConfirmed(any());
    }

    @Test
    void processPayload_missingAmount_doesNotConfirm() {
        String orderId = "order_no_amount";
        Booking booking = mock(Booking.class);
        when(booking.getId()).thenReturn(UUID.randomUUID());
        when(booking.getStatus()).thenReturn(BookingStatus.PENDING);
        when(booking.getTotalAmount()).thenReturn(500000);

        // payment.captured with no "amount" field — must be rejected, never confirmed
        String payload = """
                {
                  "event": "payment.captured",
                  "payload": {
                    "payment": {
                      "entity": {
                        "id": "pay_no_amount",
                        "order_id": "%s",
                        "status": "captured",
                        "currency": "INR"
                      }
                    }
                  }
                }
                """.formatted(orderId);

        when(bookingRepository.findByRazorpayOrderIdForUpdate(orderId)).thenReturn(Optional.of(booking));

        webhookService.processPayload(payload.getBytes(StandardCharsets.UTF_8));

        verify(bookingRepository, never()).save(any());
        verify(notificationService, never()).notifyBookingConfirmed(any());
    }

    @Test
    void verifySignature_nonHexSignature_returnsFalse() {
        assertFalse(webhookService.verifySignature("body".getBytes(StandardCharsets.UTF_8), "not-hex!!"));
    }
}
