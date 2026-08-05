package com.spacebook.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.spacebook.domain.AuditLog;
import com.spacebook.domain.Space;
import com.spacebook.domain.User;
import com.spacebook.dto.AuditLogDto;
import com.spacebook.dto.PaginatedResponse;
import com.spacebook.dto.SpaceDto;
import com.spacebook.repository.AuditLogRepository;
import com.spacebook.repository.SpaceRepository;
import com.spacebook.repository.UserRepository;
import com.spacebook.util.AuditPayload;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Application service for admin moderation: reviewing pending listings, approving them, and
 * reading the audit trail. Every privileged mutation writes an {@link AuditLog} entry.
 */
@Service
public class AdminService {

    private final SpaceRepository spaceRepository;
    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;
    private final SpaceService spaceService;
    private final ObjectMapper objectMapper;

    /**
     * Creates the admin service with the repositories it moderates and the space converter.
     */
    public AdminService(SpaceRepository spaceRepository,
                        AuditLogRepository auditLogRepository,
                        UserRepository userRepository,
                        SpaceService spaceService,
                        ObjectMapper objectMapper) {
        this.spaceRepository = spaceRepository;
        this.auditLogRepository = auditLogRepository;
        this.userRepository = userRepository;
        this.spaceService = spaceService;
        this.objectMapper = objectMapper;
    }

    /**
     * Returns active listings awaiting approval, most-recently-created handled by the caller's paging.
     *
     * @param page the zero-based page index
     * @param size the page size
     * @return the pending listings
     */
    @Transactional(readOnly = true)
    public PaginatedResponse<SpaceDto> getPendingSpaces(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Space> pending = spaceRepository.findByActiveTrueAndApprovedFalse(pageable);

        List<SpaceDto> dtos = pending.getContent().stream()
                .map(spaceService::convertToDto)
                .collect(Collectors.toList());

        return PaginatedResponse.<SpaceDto>builder()
                .items(dtos)
                .cursor(pending.hasNext() ? String.valueOf(page + 1) : null)
                .hasMore(pending.hasNext())
                .build();
    }

    /**
     * Approves a listing and records the action in the audit log, capturing the originating IP.
     *
     * @param spaceId   the listing to approve
     * @param admin     the acting admin
     * @param ipAddress the client IP the request originated from, or {@code null} if unknown
     * @return the approved listing
     * @throws IllegalArgumentException if no listing matches the identifier
     */
    @Transactional
    public SpaceDto approveSpace(UUID spaceId, User admin, String ipAddress) {
        Space space = spaceRepository.findById(spaceId)
                .orElseThrow(() -> new IllegalArgumentException("Space not found"));

        // Idempotent: re-approving an already-approved listing is a no-op and must not
        // write a duplicate audit entry.
        if (space.isApproved()) {
            return spaceService.convertToDto(space);
        }

        space.setApproved(true);
        Space saved = spaceRepository.save(space);

        auditLogRepository.save(AuditLog.builder()
                .actorId(admin.getId())
                .action("APPROVE_SPACE")
                .entityType("SPACE")
                .entityId(spaceId)
                .payload(AuditPayload.toJson(objectMapper, Map.of("approved", true)))
                .ipAddress(ipAddress)
                .build());

        return spaceService.convertToDto(saved);
    }

    /**
     * Returns audit log entries, most recent first, with actor names resolved for display.
     *
     * @param page the zero-based page index
     * @param size the page size
     * @return the audit log entries
     */
    @Transactional(readOnly = true)
    public PaginatedResponse<AuditLogDto> getAuditLog(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<AuditLog> entries = auditLogRepository.findAllByOrderByCreatedAtDesc(pageable);

        List<UUID> actorIds = entries.getContent().stream()
                .map(AuditLog::getActorId)
                .distinct()
                .collect(Collectors.toList());
        Map<UUID, String> actorNames = userRepository.findAllById(actorIds).stream()
                .collect(Collectors.toMap(User::getId, User::getFullName, (a, b) -> a));

        List<AuditLogDto> dtos = entries.getContent().stream()
                .map(toDto(actorNames::get))
                .collect(Collectors.toList());

        return PaginatedResponse.<AuditLogDto>builder()
                .items(dtos)
                .cursor(entries.hasNext() ? String.valueOf(page + 1) : null)
                .hasMore(entries.hasNext())
                .build();
    }

    private Function<AuditLog, AuditLogDto> toDto(Function<UUID, String> nameResolver) {
        return entry -> AuditLogDto.builder()
                .id(entry.getId())
                .actorId(entry.getActorId())
                .actorName(nameResolver.apply(entry.getActorId()))
                .action(entry.getAction())
                .entityType(entry.getEntityType())
                .entityId(entry.getEntityId())
                .payload(entry.getPayload())
                .ipAddress(entry.getIpAddress())
                .createdAt(entry.getCreatedAt())
                .build();
    }
}
