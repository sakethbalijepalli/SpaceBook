package com.spacebook.service;

import com.spacebook.domain.BookingStatus;
import com.spacebook.dto.BookingNotificationContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private static final String RESEND_URL = "https://api.resend.com/emails";

    private final RestTemplate restTemplate;
    private final String resendApiKey;
    private final String fromAddress;

    public NotificationService(
            RestTemplateBuilder restTemplateBuilder,
            @Value("${spacebook.resend.api-key:}") String resendApiKey,
            @Value("${spacebook.resend.from-address:SpaceBook India <noreply@spacebook.in>}") String fromAddress) {
        this.restTemplate = restTemplateBuilder.build();
        this.resendApiKey = resendApiKey;
        this.fromAddress = fromAddress;
    }

    /** Sends booking-confirmed emails + SMS to guest and host. Never throws — failures are logged only. */
    @Async
    public void notifyBookingConfirmed(BookingNotificationContext ctx) {
        String amount = formatAmount(ctx.totalAmountPaise());
        sendEmail(ctx.guestEmail(), ctx.guestName(),
                "Booking confirmed — " + ctx.spaceName(),
                guestConfirmationHtml(ctx, amount));
        sendEmail(ctx.hostEmail(), ctx.hostName(),
                "New booking received — " + ctx.spaceName(),
                hostNewBookingHtml(ctx, amount));
        sendSms(ctx.guestPhone(),
                "SpaceBook: Your booking for " + ctx.spaceName() + " on " + ctx.bookingDate()
                        + " at " + ctx.startTime() + " is confirmed. Amount: " + amount);
        sendSms(ctx.hostPhone(),
                "SpaceBook: New booking for " + ctx.spaceName() + " on " + ctx.bookingDate()
                        + " at " + ctx.startTime() + " by " + ctx.guestName() + ".");
    }

    /** Sends booking-cancelled emails + SMS to guest and host. Never throws — failures are logged only. */
    @Async
    public void notifyBookingCancelled(BookingNotificationContext ctx) {
        String byWhom = ctx.status() == BookingStatus.CANCELLED_HOST ? "host" : "guest";
        String subject = "Booking cancelled — " + ctx.spaceName();
        sendEmail(ctx.guestEmail(), ctx.guestName(), subject, cancellationHtml(ctx, byWhom));
        sendEmail(ctx.hostEmail(), ctx.hostName(), subject, cancellationHtml(ctx, byWhom));
        sendSms(ctx.guestPhone(),
                "SpaceBook: Your booking for " + ctx.spaceName() + " on " + ctx.bookingDate() + " has been cancelled.");
        sendSms(ctx.hostPhone(),
                "SpaceBook: Booking for " + ctx.spaceName() + " on " + ctx.bookingDate()
                        + " by " + ctx.guestName() + " was cancelled.");
    }

    // package-private so tests can verify without triggering real HTTP calls
    void sendEmail(String to, String recipientName, String subject, String html) {
        if (to == null || to.isBlank()) {
            log.debug("Skipping email to {} — no email address on record", recipientName);
            return;
        }
        if (resendApiKey.isBlank()) {
            log.info("[EMAIL-STUB] To: {} | Subject: {}", to, subject);
            return;
        }
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(resendApiKey);
            Map<String, Object> body = Map.of(
                    "from", fromAddress,
                    "to", List.of(to),
                    "subject", subject,
                    "html", html
            );
            restTemplate.exchange(RESEND_URL, HttpMethod.POST, new HttpEntity<>(body, headers), String.class);
            log.info("Email sent to {} | Subject: {}", to, subject);
        } catch (Exception e) {
            log.error("Failed to send email to {}: {}", to, e.getMessage());
        }
    }

    // package-private; replace with Twilio/MSG91/etc. for production SMS delivery
    void sendSms(String phone, String message) {
        log.info("[SMS-STUB] To: {} | Message: {}", phone, message);
    }

    private static String formatAmount(int paise) {
        return "₹" + paise / 100;
    }

    private static String guestConfirmationHtml(BookingNotificationContext ctx, String amount) {
        return "<p>Hi " + ctx.guestName() + ",</p>"
                + "<p>Your booking at <strong>" + ctx.spaceName() + "</strong> is confirmed.</p>"
                + "<ul>"
                + "<li><strong>Date:</strong> " + ctx.bookingDate() + "</li>"
                + "<li><strong>Time:</strong> " + ctx.startTime() + " – " + ctx.endTime() + "</li>"
                + "<li><strong>Amount paid:</strong> " + amount + "</li>"
                + "</ul>"
                + "<p>See you there!</p>"
                + "<p>— The SpaceBook Team</p>";
    }

    private static String hostNewBookingHtml(BookingNotificationContext ctx, String amount) {
        return "<p>Hi " + ctx.hostName() + ",</p>"
                + "<p>You have a new confirmed booking at <strong>" + ctx.spaceName() + "</strong>.</p>"
                + "<ul>"
                + "<li><strong>Guest:</strong> " + ctx.guestName() + " (" + ctx.guestPhone() + ")</li>"
                + "<li><strong>Date:</strong> " + ctx.bookingDate() + "</li>"
                + "<li><strong>Time:</strong> " + ctx.startTime() + " – " + ctx.endTime() + "</li>"
                + "<li><strong>Booking total:</strong> " + amount + " (your payout after platform fee is shown in your dashboard)</li>"
                + "</ul>"
                + "<p>— The SpaceBook Team</p>";
    }

    private static String cancellationHtml(BookingNotificationContext ctx, String byWhom) {
        return "<p>Hi,</p>"
                + "<p>The booking at <strong>" + ctx.spaceName() + "</strong> on " + ctx.bookingDate()
                + " (" + ctx.startTime() + " – " + ctx.endTime() + ") has been cancelled by the " + byWhom + ".</p>"
                + "<p>If you have any questions, please contact our support team.</p>"
                + "<p>— The SpaceBook Team</p>";
    }
}
