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
import org.springframework.web.util.HtmlUtils;

import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Sends booking-related email and SMS notifications, falling back to logging when delivery is not
 * configured.
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private static final String RESEND_URL = "https://api.resend.com/emails";

    private final RestTemplate restTemplate;
    private final String resendApiKey;
    private final String fromAddress;

    /**
     * Initializes the notification service with Resend settings.
     *
     * @param restTemplateBuilder the builder used to create the HTTP client
     * @param resendApiKey        the Resend API key
     * @param fromAddress         the email address used as the sender
     */
    public NotificationService(
            RestTemplateBuilder restTemplateBuilder,
            @Value("${spacebook.resend.api-key:}") String resendApiKey,
            @Value("${spacebook.resend.from-address:SpaceBook India <noreply@spacebook.in>}") String fromAddress) {
        this.restTemplate = restTemplateBuilder
                .setConnectTimeout(Duration.ofSeconds(5))
                .setReadTimeout(Duration.ofSeconds(10))
                .build();
        this.resendApiKey = resendApiKey;
        this.fromAddress = fromAddress;
    }

    /**
     * Sends booking confirmation notifications to the guest and host.
     *
     * @param ctx booking details used to build the email and SMS messages
     */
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

    /**
     * Sends booking cancellation notifications to the guest and host.
     *
     * The message wording reflects whether the cancellation was initiated by the host or the guest.
     *
     * @param ctx booking details and recipient contact information
     */
    @Async
    public void notifyBookingCancelled(BookingNotificationContext ctx) {
        String byWhom = ctx.status() == BookingStatus.CANCELLED_HOST ? "host"
                : ctx.status() == BookingStatus.CANCELLED_ADMIN ? "SpaceBook admin"
                : "guest";
        String subject = "Booking cancelled — " + ctx.spaceName();
        sendEmail(ctx.guestEmail(), ctx.guestName(), subject, cancellationHtml(ctx, byWhom));
        sendEmail(ctx.hostEmail(), ctx.hostName(), subject, cancellationHtml(ctx, byWhom));
        sendSms(ctx.guestPhone(),
                "SpaceBook: Your booking for " + ctx.spaceName() + " on " + ctx.bookingDate() + " has been cancelled.");
        sendSms(ctx.hostPhone(),
                "SpaceBook: Booking for " + ctx.spaceName() + " on " + ctx.bookingDate()
                        + " by " + ctx.guestName() + " was cancelled.");
    }

    /**
     * Sends an email notification to the specified recipient.
     *
     * <p>If no recipient address is provided, the email is skipped. When the Resend API key is not
     * configured, the method logs the message instead of sending it. Delivery failures are logged and
     * not rethrown.
     *
     * @param to the recipient email address
     * @param recipientName the recipient name used in log messages
     * @param subject the email subject
     * @param html the HTML email body
     */
    void sendEmail(String to, String recipientName, String subject, String html) {
        if (to == null || to.isBlank()) {
            log.debug("Skipping email — no email address on record for recipient");
            return;
        }
        if (resendApiKey.isBlank()) {
            log.info("[EMAIL-STUB] To: {}", maskEmail(to));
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
            log.info("Email sent to {}", maskEmail(to));
        } catch (Exception e) {
            log.error("Failed to send email to {}: {}", maskEmail(to), e.getMessage());
        }
    }

    /**
     * Logs an SMS notification.
     */
    void sendSms(String phone, String message) {
        log.info("[SMS-STUB] To: {}", maskPhone(phone));
    }

    /**
     * Masks an email address for logging, keeping only the first character of the
     * local part and the domain (e.g. {@code j***@example.com}).
     *
     * @param email the email address to mask
     * @return the masked email, or {@code "***"} if it is missing or malformed
     */
    private static String maskEmail(String email) {
        if (email == null || email.isBlank()) {
            return "***";
        }
        int at = email.indexOf('@');
        if (at <= 0) {
            return "***";
        }
        return email.charAt(0) + "***" + email.substring(at);
    }

    /**
     * Masks a phone number for logging, keeping only the last four digits
     * (e.g. {@code ******7890}).
     *
     * @param phone the phone number to mask
     * @return the masked phone number, or {@code "***"} if it is missing or too short
     */
    private static String maskPhone(String phone) {
        if (phone == null || phone.length() < 4) {
            return "***";
        }
        return "******" + phone.substring(phone.length() - 4);
    }

    /**
     * Formats a value in paise as a rupee amount string.
     *
     * @param paise the amount in paise
     * @return the amount formatted as a rupee string
     */
    private static String formatAmount(int paise) {
        return "₹" + paise / 100;
    }

    /**
     * Builds the guest confirmation email body.
     *
     * @param ctx the booking details used in the message
     * @param amount the formatted amount paid
     * @return the HTML content for the confirmation email
     */
    private static String guestConfirmationHtml(BookingNotificationContext ctx, String amount) {
        return "<p>Hi " + HtmlUtils.htmlEscape(ctx.guestName()) + ",</p>"
                + "<p>Your booking at <strong>" + HtmlUtils.htmlEscape(ctx.spaceName()) + "</strong> is confirmed.</p>"
                + "<ul>"
                + "<li><strong>Date:</strong> " + ctx.bookingDate() + "</li>"
                + "<li><strong>Time:</strong> " + ctx.startTime() + " – " + ctx.endTime() + "</li>"
                + "<li><strong>Amount paid:</strong> " + amount + "</li>"
                + "</ul>"
                + "<p>See you there!</p>"
                + "<p>— The SpaceBook Team</p>";
    }

    /**
     * Builds the host-facing HTML for a confirmed booking notification.
     *
     * @param ctx    booking details used to populate the message
     * @param amount the formatted booking total
     * @return the generated HTML content
     */
    private static String hostNewBookingHtml(BookingNotificationContext ctx, String amount) {
        return "<p>Hi " + HtmlUtils.htmlEscape(ctx.hostName()) + ",</p>"
                + "<p>You have a new confirmed booking at <strong>" + HtmlUtils.htmlEscape(ctx.spaceName()) + "</strong>.</p>"
                + "<ul>"
                + "<li><strong>Guest:</strong> " + HtmlUtils.htmlEscape(ctx.guestName())
                + " (" + HtmlUtils.htmlEscape(ctx.guestPhone()) + ")</li>"
                + "<li><strong>Date:</strong> " + ctx.bookingDate() + "</li>"
                + "<li><strong>Time:</strong> " + ctx.startTime() + " – " + ctx.endTime() + "</li>"
                + "<li><strong>Booking total:</strong> " + amount + " (your payout after platform fee is shown in your dashboard)</li>"
                + "</ul>"
                + "<p>— The SpaceBook Team</p>";
    }

    /**
     * Builds the HTML body for a booking cancellation email.
     *
     * @param ctx     the booking details to include
     * @param byWhom  the party that cancelled the booking, such as {@code guest} or {@code host}
     * @return the cancellation email HTML
     */
    private static String cancellationHtml(BookingNotificationContext ctx, String byWhom) {
        return "<p>Hi,</p>"
                + "<p>The booking at <strong>" + HtmlUtils.htmlEscape(ctx.spaceName()) + "</strong> on " + ctx.bookingDate()
                + " (" + ctx.startTime() + " – " + ctx.endTime() + ") has been cancelled by the " + byWhom + ".</p>"
                + "<p>If you have any questions, please contact our support team.</p>"
                + "<p>— The SpaceBook Team</p>";
    }
}
