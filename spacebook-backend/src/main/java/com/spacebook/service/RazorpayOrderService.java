package com.spacebook.service;

import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.UUID;

/**
 * Creates Razorpay payment orders. When API keys are configured a real order is created (test or
 * live, depending on the key); otherwise — or on any SDK failure — a mock order id is returned so
 * booking creation never breaks in local/dev environments.
 */
@Service
public class RazorpayOrderService {

    private static final Logger log = LoggerFactory.getLogger(RazorpayOrderService.class);

    private static final String MOCK_PREFIX = "order_mock_";

    private final String keyId;
    private final String keySecret;

    /**
     * Creates the service with the configured Razorpay API credentials (may be blank locally).
     */
    public RazorpayOrderService(@Value("${spacebook.razorpay.key-id:}") String keyId,
                                @Value("${spacebook.razorpay.key-secret:}") String keySecret) {
        this.keyId = keyId;
        this.keySecret = keySecret;
    }

    /**
     * Creates a payment order and returns its id.
     *
     * @param amountPaise the order amount in paise
     * @param currency    the ISO currency code, e.g. {@code INR}
     * @param receipt     a caller-supplied receipt reference
     * @return the Razorpay order id, or a mock id only when Razorpay is unconfigured
     * @throws IllegalStateException if Razorpay is configured but order creation fails — minting a
     *                               mock id here would persist a booking referencing an order
     *                               Razorpay will never confirm, breaking the booking↔payment contract
     */
    public String createOrder(int amountPaise, String currency, String receipt) {
        if (keyId.isBlank() || keySecret.isBlank()) {
            return mockOrderId();
        }
        try {
            RazorpayClient client = new RazorpayClient(keyId, keySecret);
            JSONObject request = new JSONObject();
            request.put("amount", amountPaise);
            request.put("currency", currency);
            request.put("receipt", receipt);
            Order order = client.orders.create(request);
            return order.get("id");
        } catch (Exception ex) {
            log.error("Razorpay order creation failed", ex);
            throw new IllegalStateException("Razorpay order creation failed", ex);
        }
    }

    /**
     * Checks the signature Razorpay Checkout hands to the browser: HMAC-SHA256 of
     * {@code orderId|paymentId}, keyed with the API secret.
     *
     * <p>Without API keys only mock orders are accepted, so local bookings still work and a real
     * order can never be confirmed unverified.
     *
     * @param orderId   the order id stored on the booking, never one supplied by the client
     * @param paymentId the payment id from checkout
     * @param signature the hex signature from checkout
     * @return whether the payment is genuine for this order
     */
    public boolean isGenuinePayment(String orderId, String paymentId, String signature) {
        if (orderId == null || paymentId == null || paymentId.isBlank()) {
            return false;
        }
        if (keyId.isBlank() || keySecret.isBlank()) {
            return orderId.startsWith(MOCK_PREFIX);
        }
        if (signature == null) {
            return false;
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(keySecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] expected = mac.doFinal((orderId + "|" + paymentId).getBytes(StandardCharsets.UTF_8));
            return MessageDigest.isEqual(expected, HexFormat.of().parseHex(signature));
        } catch (GeneralSecurityException | IllegalArgumentException ex) {
            log.warn("Could not verify payment signature: {}", ex.getMessage());
            return false;
        }
    }

    private String mockOrderId() {
        return MOCK_PREFIX + UUID.randomUUID().toString().replace("-", "").substring(0, 14);
    }
}
