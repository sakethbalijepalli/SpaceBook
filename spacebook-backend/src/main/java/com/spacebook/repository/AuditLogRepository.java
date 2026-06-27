package com.spacebook.repository;

import com.spacebook.domain.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

/**
 * Data access for {@link AuditLog} entries.
 */
@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {

    /** Returns audit log entries most recent first. */
    Page<AuditLog> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
