package com.spacebook.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.spacebook.domain.AuditLog;
import com.spacebook.domain.Space;
import com.spacebook.domain.User;
import com.spacebook.domain.UserRole;
import com.spacebook.dto.PaginatedResponse;
import com.spacebook.dto.SpaceDto;
import com.spacebook.repository.AuditLogRepository;
import com.spacebook.repository.SpaceRepository;
import com.spacebook.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.Collections;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminServiceTest {

    @Mock
    private SpaceRepository spaceRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private SpaceService spaceService;

    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @InjectMocks
    private AdminService adminService;

    @Captor
    private ArgumentCaptor<AuditLog> auditLogCaptor;

    private User admin;
    private Space space;
    private UUID spaceId;

    @BeforeEach
    void setUp() {
        admin = User.builder()
                .id(UUID.randomUUID())
                .phone("+919000000000")
                .fullName("SpaceBook Admin")
                .role(UserRole.ADMIN)
                .verified(true)
                .build();

        spaceId = UUID.randomUUID();
        space = Space.builder()
                .id(spaceId)
                .title("Pending Studio")
                .active(true)
                .approved(false)
                .build();
    }

    @Test
    void approveSpace_flipsApprovalAndWritesAuditLog() {
        when(spaceRepository.findById(spaceId)).thenReturn(java.util.Optional.of(space));
        when(spaceRepository.save(any(Space.class))).thenAnswer(inv -> inv.getArgument(0));
        when(spaceService.convertToDto(any(Space.class))).thenReturn(new SpaceDto());

        adminService.approveSpace(spaceId, admin, "203.0.113.7");

        assertTrue(space.isApproved(), "space should be approved after approveSpace");
        verify(auditLogRepository).save(auditLogCaptor.capture());

        AuditLog entry = auditLogCaptor.getValue();
        assertEquals(admin.getId(), entry.getActorId());
        assertEquals("APPROVE_SPACE", entry.getAction());
        assertEquals("SPACE", entry.getEntityType());
        assertEquals(spaceId, entry.getEntityId());
        assertEquals("{\"approved\":true}", entry.getPayload());
        assertEquals("203.0.113.7", entry.getIpAddress());
    }

    @Test
    void approveSpace_alreadyApproved_isNoOpAndWritesNoAudit() {
        space.setApproved(true);
        when(spaceRepository.findById(spaceId)).thenReturn(java.util.Optional.of(space));
        when(spaceService.convertToDto(space)).thenReturn(new SpaceDto());

        adminService.approveSpace(spaceId, admin, "203.0.113.7");

        verify(auditLogRepository, never()).save(any());
        verify(spaceRepository, never()).save(any());
    }

    @Test
    void approveSpace_missingSpace_throws() {
        when(spaceRepository.findById(spaceId)).thenReturn(java.util.Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> adminService.approveSpace(spaceId, admin, "203.0.113.7"));
        verify(auditLogRepository, never()).save(any());
    }

    @Test
    void getPendingSpaces_returnsPage() {
        Page<Space> page = new PageImpl<>(Collections.singletonList(space));
        when(spaceRepository.findByActiveTrueAndApprovedFalse(any(Pageable.class))).thenReturn(page);
        when(spaceService.convertToDto(space)).thenReturn(new SpaceDto());

        PaginatedResponse<SpaceDto> res = adminService.getPendingSpaces(0, 20);

        assertEquals(1, res.getItems().size());
        assertFalse(res.isHasMore());
    }

    @Test
    void getAuditLog_resolvesActorNames() {
        AuditLog entry = AuditLog.builder()
                .id(UUID.randomUUID())
                .actorId(admin.getId())
                .action("APPROVE_SPACE")
                .entityType("SPACE")
                .entityId(spaceId)
                .build();
        when(auditLogRepository.findAllByOrderByCreatedAtDesc(any(Pageable.class)))
                .thenReturn(new PageImpl<>(Collections.singletonList(entry)));
        when(userRepository.findAllById(any())).thenReturn(Collections.singletonList(admin));

        PaginatedResponse<com.spacebook.dto.AuditLogDto> res = adminService.getAuditLog(0, 50);

        assertEquals(1, res.getItems().size());
        assertEquals("SpaceBook Admin", res.getItems().get(0).getActorName());
        assertEquals("APPROVE_SPACE", res.getItems().get(0).getAction());
    }
}
