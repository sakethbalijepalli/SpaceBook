package com.spacebook.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.spacebook.domain.Booking;
import com.spacebook.domain.BookingStatus;
import com.spacebook.dto.BookingNotificationContext;
import com.spacebook.dto.RazorpayWebhookPayload;
import com.spacebook.repository.BookingRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Optional;

/**
 * Verifies Razorpay webhook signatures and confirms bookings on captured payments.
 */
@Service
public class WebhookService {

    private static final Logger log = LoggerFactory.getLogger(WebhookService.class);
    private static final String HMAC_SHA256 = "HmacSHA256";

    private final BookingRepository bookingRepository;
    private final ObjectMapper objectMapper;
    private final NotificationService notificationService;
    private final String webhookSecret;

    /**
     * Creates a webhook service with its required dependencies.
     *
     * @param webhookSecret the HMAC secret used to verify Razorpay webhook signatures
     */
    public WebhookService(
            BookingRepository bookingRepository,
            ObjectMapper objectMapper,
            NotificationService notificationService,
            @Value("${spacebook.razorpay.webhook-secret:}") String webhookSecret) {
        this.bookingRepository = bookingRepository;
        this.objectMapper = objectMapper;
        this.notificationService = notificationService;
        this.webhookSecret = webhookSecret;
    }

    /**
         * Verifies a Razorpay webhook signature.
         *
         * @param rawBody   the webhook request body
         * @param signature the hex-encoded value from the {@code X-Razorpay-Signature} header
         * @return {@code true} if the signature matches the request body, {@code false} otherwise
         */
    public boolean verifySignature(byte[] rawBody, String signature) {
        if (webhookSecret == null || webhookSecret.isBlank()) {
            log.warn("RAZORPAY_WEBHOOK_SECRET is not configured; rejecting webhook");
            return false;
        }
        try {
            Mac mac = Mac.getInstance(HMAC_SHA256);
            mac.init(new SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8), HMAC_SHA256));
            byte[] computed = mac.doFinal(rawBody);
            byte[] provided = HexFormat.of().parseHex(signature);
            return MessageDigest.isEqual(computed, provided);
        } catch (NoSuchAlgorithmException | InvalidKeyException | IllegalArgumentException e) {
            log.error("HMAC verification error", e);
            return false;
        }
    }

    /**
     * Processes a verified Razorpay webhook payload and confirms the matching booking for a captured payment.
     *
     * @param rawBody the webhook JSON payload bytes
     */
    @Transactional
    public void processPayload(byte[] rawBody) {
        RazorpayWebhookPayload webhook;
        try {
            webhook = objectMapper.readValue(rawBody, RazorpayWebhookPayload.class);
        } catch (IOException e) {
            log.error("Failed to parse Razorpay webhook payload", e);
            return;
        }

        if (!"payment.captured".equals(webhook.event())) {
            log.debug("Ignoring Razorpay event: {}", webhook.event());
            return;
        }

        if (webhook.payload() == null || webhook.payload().payment() == null
                || webhook.payload().payment().entity() == null) {
            log.warn("payment.captured event missing payload.payment.entity — ignoring");
            return;
        }
        RazorpayWebhookPayload.PaymentEntity payment = webhook.payload().payment().entity();
        String orderId = payment.orderId();
        String paymentId = payment.id();

        if (orderId == null || paymentId == null) {
            log.warn("payment.captured event missing order_id or payment id — ignoring");
            return;
        }

        Optional<Booking> bookingOpt = bookingRepository.findByRazorpayOrderIdForUpdate(orderId);
        if (bookingOpt.isEmpty()) {
            log.warn("No booking found for Razorpay order ID: {}", orderId);
            return;
        }

        Booking booking = bookingOpt.get();

        if (booking.getStatus() == BookingStatus.CONFIRMED) {
            log.debug("Booking {} already confirmed; skipping duplicate webhook", booking.getId());
            return;
        }
        if (booking.getStatus() != BookingStatus.PENDING) {
            log.warn("Cannot confirm booking {} with status {}", booking.getId(), booking.getStatus());
            return;
        }

        // Cross-check captured amount against the booking record (spec §7.5).
        // A missing amount is treated as a hard rejection — never confirm without a verified amount.
        if (payment.amount() == null || payment.amount() != booking.getTotalAmount()) {
            log.error("Missing or mismatched amount for booking {}: webhook={} paise, booking={} paise — rejecting",
                    booking.getId(), payment.amount(), booking.getTotalAmount());
            return;
        }

        booking.setStatus(BookingStatus.CONFIRMED);
        booking.setRazorpayPaymentId(paymentId);
        bookingRepository.save(booking);
        log.info("Booking {} confirmed via Razorpay payment {}", booking.getId(), paymentId);

        // Build context while JPA session is still open (lazy associations are safe to access here)
        BookingNotificationContext ctx = new BookingNotificationContext(
                booking.getId().toString(),
                booking.getSpace().getTitle(),
                booking.getGuest().getFullName(),
                booking.getGuest().getPhone(),
                booking.getGuest().getEmail(),
                booking.getSpace().getHost().getFullName(),
                booking.getSpace().getHost().getPhone(),
                booking.getSpace().getHost().getEmail(),
                booking.getBookingDate(),
                booking.getStartTime(),
                booking.getEndTime(),
                booking.getTotalAmount(),
                BookingStatus.CONFIRMED
        );
        runAfterCommit(() -> notificationService.notifyBookingConfirmed(ctx));
    }

    /**
     * Runs the given action only after the current transaction commits.
     *
     * <p>This prevents sending a confirmation notification for a booking whose transaction
     * later rolls back. If no transaction is active (e.g. in unit tests) the action runs
     * immediately.
     *
     * @param action the action to run after commit
     */
    private void runAfterCommit(Runnable action) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    action.run();
                }
            });
        } else {
            action.run();
        }
    }
}
