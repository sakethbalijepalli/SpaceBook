package com.spacebook.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/**
 * An immutable record of a privileged action taken by an admin, used for an audit trail.
 */
@Entity
@Table(name = "audit_log", indexes = {
    @Index(name = "idx_audit_log_created_at", columnList = "created_at"),
    @Index(name = "idx_audit_log_actor_id", columnList = "actor_id"),
})
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    /** The id of the user who performed the action. */
    @Column(name = "actor_id", nullable = false)
    private UUID actorId;

    /** A short, stable action code, e.g. {@code APPROVE_SPACE}. */
    @Column(name = "action", nullable = false, length = 50)
    private String action;

    /** The type of entity acted upon, e.g. {@code SPACE}. */
    @Column(name = "entity_type", nullable = false, length = 50)
    private String entityType;

    /** The id of the affected entity, if any. */
    @Column(name = "entity_id")
    private UUID entityId;

    /** Optional JSON snapshot describing the action's details, e.g. {@code {"approved":true}}. */
    @Column(name = "payload", columnDefinition = "TEXT")
    private String payload;

    /** The client IP address the action originated from, if known (IPv4 or IPv6). */
    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    protected void onCreate() {
        // Default the timestamp on persist, but preserve any explicitly supplied value.
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }

    // Default Constructor
    public AuditLog() {}

    // All-args Constructor
    public AuditLog(UUID id, UUID actorId, String action, String entityType, UUID entityId,
                    String payload, String ipAddress, Instant createdAt) {
        this.id = id;
        this.actorId = actorId;
        this.action = action;
        this.entityType = entityType;
        this.entityId = entityId;
        this.payload = payload;
        this.ipAddress = ipAddress;
        this.createdAt = createdAt;
    }

    // Getters and Setters
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getActorId() { return actorId; }
    public void setActorId(UUID actorId) { this.actorId = actorId; }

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

    // Builder
    public static AuditLogBuilder builder() {
        return new AuditLogBuilder();
    }

    public static class AuditLogBuilder {
        private UUID id;
        private UUID actorId;
        private String action;
        private String entityType;
        private UUID entityId;
        private String payload;
        private String ipAddress;
        private Instant createdAt;

        public AuditLogBuilder id(UUID id) { this.id = id; return this; }
        public AuditLogBuilder actorId(UUID actorId) { this.actorId = actorId; return this; }
        public AuditLogBuilder action(String action) { this.action = action; return this; }
        public AuditLogBuilder entityType(String entityType) { this.entityType = entityType; return this; }
        public AuditLogBuilder entityId(UUID entityId) { this.entityId = entityId; return this; }
        public AuditLogBuilder payload(String payload) { this.payload = payload; return this; }
        public AuditLogBuilder ipAddress(String ipAddress) { this.ipAddress = ipAddress; return this; }
        public AuditLogBuilder createdAt(Instant createdAt) { this.createdAt = createdAt; return this; }

        public AuditLog build() {
            return new AuditLog(id, actorId, action, entityType, entityId, payload, ipAddress, createdAt);
        }
    }
}
