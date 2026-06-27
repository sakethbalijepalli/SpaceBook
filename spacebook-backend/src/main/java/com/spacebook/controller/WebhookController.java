package com.spacebook.controller;

import com.spacebook.service.WebhookService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST endpoint that receives and verifies payment provider webhooks.
 */
@RestController
@RequestMapping("/webhooks")
public class WebhookController {

    private static final Logger log = LoggerFactory.getLogger(WebhookController.class);
    private final WebhookService webhookService;

    /**
     * Creates a webhook controller with the given webhook service.
     *
     * @param webhookService the service used to verify and process webhook payloads
     */
    public WebhookController(WebhookService webhookService) {
        this.webhookService = webhookService;
    }

    /**
         * Handles Razorpay payment webhooks.
         *
         * Verifies the HMAC signature from the {@code X-Razorpay-Signature} header before processing
         * the request body.
         *
         * @param signature the value of the {@code X-Razorpay-Signature} header
         * @param rawBody   the raw request body
         * @return          {@code 200 OK} when the payload is accepted, {@code 400 Bad Request} otherwise
         */
    @PostMapping(value = "/razorpay", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> handleRazorpayWebhook(
            @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature,
            @RequestBody byte[] rawBody
    ) {
        if (signature == null || !webhookService.verifySignature(rawBody, signature)) {
            log.warn("Razorpay webhook rejected: missing or invalid HMAC signature");
            return ResponseEntity.badRequest().build();
        }
        webhookService.processPayload(rawBody);
        return ResponseEntity.ok().build();
    }
}
