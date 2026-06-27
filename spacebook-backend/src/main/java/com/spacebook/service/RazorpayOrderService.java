package com.spacebook.service;

import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Creates Razorpay payment orders. When API keys are configured a real order is created (test or
 * live, depending on the key); otherwise — or on any SDK failure — a mock order id is returned so
 * booking creation never breaks in local/dev environments.
 */
@Service
public class RazorpayOrderService {

    private static final Logger log = LoggerFactory.getLogger(RazorpayOrderService.class);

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

    private String mockOrderId() {
        return "order_mock_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14);
    }
}
