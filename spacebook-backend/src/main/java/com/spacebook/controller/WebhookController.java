package com.spacebook.controller;

import com.spacebook.service.WebhookService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/webhooks")
public class WebhookController {

    private static final Logger log = LoggerFactory.getLogger(WebhookController.class);
    private final WebhookService webhookService;

    public WebhookController(WebhookService webhookService) {
        this.webhookService = webhookService;
    }

    /**
     * Razorpay calls this endpoint after a payment event.
     * No JWT auth — authenticated via HMAC-SHA256 signature in X-Razorpay-Signature header.
     * Per §7.5: signature must be verified before processing any payload.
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
