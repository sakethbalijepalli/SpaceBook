package com.spacebook.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * API representation of an audit log entry, including the resolved actor name for display.
 */
public class AuditLogDto {
    private UUID id;
    private UUID actorId;
    private String actorName;
    private String action;
    private String entityType;
    private UUID entityId;
    private String payload;
    private String ipAddress;
    private Instant createdAt;

    public AuditLogDto() {}

    public AuditLogDto(UUID id, UUID actorId, String actorName, String action, String entityType, UUID entityId,
                       String payload, String ipAddress, Instant createdAt) {
        this.id = id;
        this.actorId = actorId;
        this.actorName = actorName;
        this.action = action;
        this.entityType = entityType;
        this.entityId = entityId;
        this.payload = payload;
        this.ipAddress = ipAddress;
        this.createdAt = createdAt;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getActorId() { return actorId; }
    public void setActorId(UUID actorId) { this.actorId = actorId; }

    public String getActorName() { return actorName; }
    public void setActorName(String actorName) { this.actorName = actorName; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public String getEntityType() { return entityType; }
    public void setEntityType(String entityType) { this.entityType = entityType; }

    public UUID getEntityId() { return entityId; }
    public void setEntityId(UUID entityId) { this.entityId = entityId; }

    public String getPayload() { return payload; }
    public void setPayload(String payload) { this.payload = payload; }

    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public static AuditLogDtoBuilder builder() {
        return new AuditLogDtoBuilder();
    }

    public static class AuditLogDtoBuilder {
        private UUID id;
        private UUID actorId;
        private String actorName;
        private String action;
        private String entityType;
        private UUID entityId;
        private String payload;
        private String ipAddress;
        private Instant createdAt;

        public AuditLogDtoBuilder id(UUID id) { this.id = id; return this; }
        public AuditLogDtoBuilder actorId(UUID actorId) { this.actorId = actorId; return this; }
        public AuditLogDtoBuilder actorName(String actorName) { this.actorName = actorName; return this; }
        public AuditLogDtoBuilder action(String action) { this.action = action; return this; }
        public AuditLogDtoBuilder entityType(String entityType) { this.entityType = entityType; return this; }
        public AuditLogDtoBuilder entityId(UUID entityId) { this.entityId = entityId; return this; }
        public AuditLogDtoBuilder payload(String payload) { this.payload = payload; return this; }
        public AuditLogDtoBuilder ipAddress(String ipAddress) { this.ipAddress = ipAddress; return this; }
        public AuditLogDtoBuilder createdAt(Instant createdAt) { this.createdAt = createdAt; return this; }

        public AuditLogDto build() {
            return new AuditLogDto(id, actorId, actorName, action, entityType, entityId, payload, ipAddress, createdAt);
        }
    }
}
