-- V4 — Complete the audit_log schema
-- Adds the payload and ip_address columns deferred in V3 (see OQ-002 residual notes), bringing the
-- audit trail in line with the full spec. Portable types are used so the same migration runs on
-- both Postgres (prod) and H2 (dev/test): TEXT for the JSON payload, VARCHAR(45) for the client IP
-- (long enough for an IPv4-mapped IPv6 address).

ALTER TABLE audit_log ADD COLUMN payload TEXT;
ALTER TABLE audit_log ADD COLUMN ip_address VARCHAR(45);
