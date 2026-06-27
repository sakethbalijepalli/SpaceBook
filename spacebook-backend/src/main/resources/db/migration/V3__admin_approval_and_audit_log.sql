-- V3 — Admin approval workflow and audit log
-- Adds an approval gate to listings and a minimal audit trail for admin actions.

-- 1. Approval flag on spaces. New rows default to FALSE (pending review); existing
--    rows are grandfathered to TRUE so the current public catalogue keeps working.
ALTER TABLE spaces ADD COLUMN is_approved BOOLEAN NOT NULL DEFAULT FALSE;
UPDATE spaces SET is_approved = TRUE;

CREATE INDEX idx_spaces_is_approved ON spaces(is_approved);

-- 2. Audit log — a lean subset of the full spec schema (payload/ip_address omitted
--    for now; see OQ-002 residual notes).
CREATE TABLE audit_log (
    id          UUID PRIMARY KEY,
    actor_id    UUID        NOT NULL REFERENCES users(id),
    action      VARCHAR(50) NOT NULL,
    entity_type VARCHAR(50) NOT NULL,
    entity_id   UUID,
    created_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_audit_log_created_at ON audit_log(created_at);
CREATE INDEX idx_audit_log_actor_id ON audit_log(actor_id);
