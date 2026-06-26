package com.spacebook.controller;

import com.spacebook.service.WebhookService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WebhookControllerTest {

    @Mock
    private WebhookService webhookService;

    private WebhookController webhookController;

    @BeforeEach
    void setUp() {
        webhookController = new WebhookController(webhookService);
    }

    // ── signature missing ────────────────────────────────────────────────

    @Test
    void handleRazorpayWebhook_missingSignature_returns400() {
        byte[] body = "{\"event\":\"payment.captured\"}".getBytes();

        ResponseEntity<Void> result = webhookController.handleRazorpayWebhook(null, body);

        assertEquals(HttpStatus.BAD_REQUEST, result.getStatusCode());
        verify(webhookService, never()).verifySignature(any(), any());
        verify(webhookService, never()).processPayload(any());
    }

    // ── signature invalid ────────────────────────────────────────────────

    @Test
    void handleRazorpayWebhook_invalidSignature_returns400() {
        byte[] body = "{\"event\":\"payment.captured\"}".getBytes();
        when(webhookService.verifySignature(body, "badsig")).thenReturn(false);

        ResponseEntity<Void> result = webhookController.handleRazorpayWebhook("badsig", body);

        assertEquals(HttpStatus.BAD_REQUEST, result.getStatusCode());
        verify(webhookService).verifySignature(body, "badsig");
        verify(webhookService, never()).processPayload(any());
    }

    // ── signature valid ──────────────────────────────────────────────────

    @Test
    void handleRazorpayWebhook_validSignature_returns200AndProcesses() {
        byte[] body = "{\"event\":\"payment.captured\"}".getBytes();
        String sig = "validsig";
        when(webhookService.verifySignature(body, sig)).thenReturn(true);

        ResponseEntity<Void> result = webhookController.handleRazorpayWebhook(sig, body);

        assertEquals(HttpStatus.OK, result.getStatusCode());
        verify(webhookService).verifySignature(body, sig);
        verify(webhookService).processPayload(body);
    }

    @Test
    void handleRazorpayWebhook_validSignature_passesRawBodyToProcessPayload() {
        byte[] body = "{\"event\":\"payment.failed\"}".getBytes();
        String sig = "anysig";
        when(webhookService.verifySignature(any(), eq(sig))).thenReturn(true);

        webhookController.handleRazorpayWebhook(sig, body);

        verify(webhookService).processPayload(body);
    }

    // ── edge cases ───────────────────────────────────────────────────────

    @Test
    void handleRazorpayWebhook_emptyBody_invalidSignature_returns400() {
        byte[] body = new byte[0];
        when(webhookService.verifySignature(body, "emptysig")).thenReturn(false);

        ResponseEntity<Void> result = webhookController.handleRazorpayWebhook("emptysig", body);

        assertEquals(HttpStatus.BAD_REQUEST, result.getStatusCode());
        verify(webhookService, never()).processPayload(any());
    }

    @Test
    void handleRazorpayWebhook_validSignature_responseBodyIsEmpty() {
        byte[] body = "{}".getBytes();
        when(webhookService.verifySignature(body, "sig")).thenReturn(true);

        ResponseEntity<Void> result = webhookController.handleRazorpayWebhook("sig", body);

        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertNull(result.getBody());
    }
}