package com.spacebook.service;

import com.spacebook.domain.BookingStatus;
import com.spacebook.dto.BookingNotificationContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private RestTemplateBuilder restTemplateBuilder;

    @Mock
    private RestTemplate restTemplate;

    private static final String RESEND_KEY = "re_test_key";
    private static final String FROM = "SpaceBook <noreply@spacebook.in>";

    private NotificationService service;

    @BeforeEach
    void setUp() {
        when(restTemplateBuilder.setConnectTimeout(any())).thenReturn(restTemplateBuilder);
        when(restTemplateBuilder.setReadTimeout(any())).thenReturn(restTemplateBuilder);
        when(restTemplateBuilder.build()).thenReturn(restTemplate);
        service = new NotificationService(restTemplateBuilder, RESEND_KEY, FROM);
    }

    private BookingNotificationContext sampleCtx(BookingStatus status) {
        return new BookingNotificationContext(
                "booking-123",
                "The Grand Studio",
                "Arjun Sharma",
                "+919876543210",
                "arjun@test.com",
                "Priya Host",
                "+919000000000",
                "priya@host.com",
                LocalDate.of(2026, 8, 15),
                LocalTime.of(10, 0),
                LocalTime.of(12, 0),
                300000,
                status
        );
    }

    // ─── sendEmail ────────────────────────────────────────────────────────

    @Test
    void sendEmail_withApiKey_callsResend() {
        when(restTemplate.exchange(anyString(), any(), any(), eq(String.class)))
                .thenReturn(ResponseEntity.ok("{}"));

        service.sendEmail("user@test.com", "Test User", "Hello", "<p>body</p>");

        verify(restTemplate).exchange(anyString(), any(), any(), eq(String.class));
    }

    @Test
    void sendEmail_noApiKey_stubsWithoutHttpCall() {
        NotificationService noKey = new NotificationService(restTemplateBuilder, "", FROM);

        noKey.sendEmail("user@test.com", "Test User", "Hello", "<p>body</p>");

        verifyNoInteractions(restTemplate);
    }

    @Test
    void sendEmail_nullAddress_skipsWithoutHttpCall() {
        service.sendEmail(null, "Ghost User", "Hello", "<p>body</p>");

        verifyNoInteractions(restTemplate);
    }

    @Test
    void sendEmail_blankAddress_skipsWithoutHttpCall() {
        service.sendEmail("  ", "Ghost User", "Hello", "<p>body</p>");

        verifyNoInteractions(restTemplate);
    }

    @Test
    void sendEmail_resendThrows_doesNotPropagate() {
        when(restTemplate.exchange(anyString(), any(), any(), eq(String.class)))
                .thenThrow(new RuntimeException("network error"));

        assertDoesNotThrow(() -> service.sendEmail("user@test.com", "Test", "Subj", "<p>hi</p>"));
    }

    // ─── sendSms (stub) ──────────────────────────────────────────────────

    @Test
    void sendSms_alwaysSucceeds() {
        assertDoesNotThrow(() -> service.sendSms("+919876543210", "Your booking is confirmed."));
    }

    // ─── notifyBookingConfirmed ──────────────────────────────────────────

    @Test
    void notifyBookingConfirmed_sendsEmailsToBothParties() {
        when(restTemplate.exchange(anyString(), any(), any(), eq(String.class)))
                .thenReturn(ResponseEntity.ok("{}"));

        service.notifyBookingConfirmed(sampleCtx(BookingStatus.CONFIRMED));

        // Two emails: one to guest, one to host
        verify(restTemplate, times(2)).exchange(anyString(), any(), any(), eq(String.class));
    }

    @Test
    void notifyBookingConfirmed_guestWithNoEmail_sendsOnlyHostEmail() {
        BookingNotificationContext ctx = new BookingNotificationContext(
                "booking-xyz", "Studio X",
                "No Email Guest", "+919999999999", null,  // null email
                "Host Name", "+910000000000", "host@test.com",
                LocalDate.of(2026, 9, 1), LocalTime.of(9, 0), LocalTime.of(11, 0),
                200000, BookingStatus.CONFIRMED
        );
        when(restTemplate.exchange(anyString(), any(), any(), eq(String.class)))
                .thenReturn(ResponseEntity.ok("{}"));

        service.notifyBookingConfirmed(ctx);

        // Only host email sent
        verify(restTemplate, times(1)).exchange(anyString(), any(), any(), eq(String.class));
    }

    // ─── notifyBookingCancelled ──────────────────────────────────────────

    @Test
    void notifyBookingCancelled_byGuest_sendsCancellationEmails() {
        when(restTemplate.exchange(anyString(), any(), any(), eq(String.class)))
                .thenReturn(ResponseEntity.ok("{}"));

        service.notifyBookingCancelled(sampleCtx(BookingStatus.CANCELLED_GUEST));

        verify(restTemplate, times(2)).exchange(anyString(), any(), any(), eq(String.class));
    }

    @Test
    void notifyBookingCancelled_byHost_sendsCancellationEmails() {
        when(restTemplate.exchange(anyString(), any(), any(), eq(String.class)))
                .thenReturn(ResponseEntity.ok("{}"));

        service.notifyBookingCancelled(sampleCtx(BookingStatus.CANCELLED_HOST));

        verify(restTemplate, times(2)).exchange(anyString(), any(), any(), eq(String.class));
    }
}
