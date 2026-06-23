package com.spacebook.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.spacebook.domain.Booking;
import com.spacebook.domain.BookingStatus;
import com.spacebook.repository.BookingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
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

    private WebhookService webhookService;

    private static final String SECRET = "test-webhook-secret";

    @BeforeEach
    void setUp() {
        webhookService = new WebhookService(bookingRepository, new ObjectMapper(), SECRET);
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
        WebhookService noSecret = new WebhookService(bookingRepository, new ObjectMapper(), "");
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

    @Test
    void processPayload_paymentCaptured_confirmsBooking() {
        String orderId  = "order_test123";
        String paymentId = "pay_test456";
        Booking booking = Booking.builder()
                .id(UUID.randomUUID())
                .razorpayOrderId(orderId)
                .status(BookingStatus.PENDING)
                .build();

        when(bookingRepository.findByRazorpayOrderId(orderId)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(any(Booking.class))).thenReturn(booking);

        byte[] body = CAPTURED_TEMPLATE.formatted(paymentId, orderId).getBytes(StandardCharsets.UTF_8);
        webhookService.processPayload(body);

        assertEquals(BookingStatus.CONFIRMED, booking.getStatus());
        assertEquals(paymentId, booking.getRazorpayPaymentId());
        verify(bookingRepository).save(booking);
    }

    @Test
    void processPayload_alreadyConfirmed_isIdempotent() {
        String orderId = "order_already";
        Booking booking = Booking.builder()
                .id(UUID.randomUUID())
                .razorpayOrderId(orderId)
                .status(BookingStatus.CONFIRMED)
                .build();

        when(bookingRepository.findByRazorpayOrderId(orderId)).thenReturn(Optional.of(booking));

        byte[] body = CAPTURED_TEMPLATE.formatted("pay_new", orderId).getBytes(StandardCharsets.UTF_8);
        webhookService.processPayload(body);

        verify(bookingRepository, never()).save(any());
    }

    @Test
    void processPayload_orderNotFound_doesNotThrow() {
        when(bookingRepository.findByRazorpayOrderId("order_nonexistent")).thenReturn(Optional.empty());

        byte[] body = CAPTURED_TEMPLATE.formatted("pay_x", "order_nonexistent").getBytes(StandardCharsets.UTF_8);
        assertDoesNotThrow(() -> webhookService.processPayload(body));
        verify(bookingRepository, never()).save(any());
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

        verify(bookingRepository, never()).findByRazorpayOrderId(any());
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void processPayload_malformedJson_doesNotThrow() {
        assertDoesNotThrow(() ->
                webhookService.processPayload("{not valid json".getBytes(StandardCharsets.UTF_8)));
        verify(bookingRepository, never()).save(any());
    }
}
