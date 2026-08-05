package com.spacebook.util;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;

/**
 * Serializes audit-log payloads to JSON.
 */
public final class AuditPayload {

    private AuditPayload() {}

    /**
     * Serializes a payload map to JSON for {@code audit_log.payload}.
     *
     * @param objectMapper the shared Jackson mapper
     * @param payload      the fields to record
     * @return the serialized JSON, or {@code null} if serialization fails
     */
    public static String toJson(ObjectMapper objectMapper, Map<String, ?> payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException ex) {
            return null;
        }
    }
}
