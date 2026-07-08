package com.spacebook.controller;

import com.spacebook.domain.User;
import com.spacebook.dto.ApiResponse;
import com.spacebook.dto.AuditLogDto;
import com.spacebook.dto.PaginatedResponse;
import com.spacebook.dto.SpaceDto;
import com.spacebook.repository.UserRepository;
import com.spacebook.security.UserPrincipal;
import com.spacebook.service.AdminService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;
import java.util.UUID;

/**
 * Admin-only endpoints for moderating listings and reading the audit trail. Every method is
 * additionally guarded by {@link PreAuthorize} as defense-in-depth over the URL-level role rule.
 */
@RestController
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    /** Upper bound on page size to avoid memory-heavy queries from oversized requests. */
    private static final int MAX_PAGE_SIZE = 100;

    private final AdminService adminService;
    private final UserRepository userRepository;

    /**
     * Creates the admin controller with the moderation service and user lookup.
     */
    public AdminController(AdminService adminService, UserRepository userRepository) {
        this.adminService = adminService;
        this.userRepository = userRepository;
    }

    /**
     * Lists active listings awaiting approval.
     *
     * @param page the zero-based page index
     * @param size the page size
     * @return the pending listings
     */
    @GetMapping("/spaces/pending")
    public ResponseEntity<ApiResponse<PaginatedResponse<SpaceDto>>> getPendingSpaces(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(
                adminService.getPendingSpaces(clampPage(page), clampSize(size))));
    }

    /**
     * Approves a pending listing, recording the action in the audit log.
     *
     * @param id            the listing identifier
     * @param userPrincipal the authenticated admin principal
     * @param request       the HTTP request, used to capture the originating client IP
     * @return the approved listing, a 401 if no principal is present, or a 400 on failure
     */
    @PutMapping("/spaces/{id}/approve")
    public ResponseEntity<ApiResponse<SpaceDto>> approveSpace(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal userPrincipal,
            HttpServletRequest request) {
        if (userPrincipal == null) {
            return ResponseEntity.status(401).build();
        }
        Optional<User> admin = userRepository.findById(userPrincipal.getId());
        if (admin.isEmpty()) {
            return ResponseEntity.status(401).build();
        }
        try {
            return ResponseEntity.ok(ApiResponse.ok(
                    adminService.approveSpace(id, admin.get(), clientIp(request))));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(ApiResponse.error("BAD_REQUEST", ex.getMessage()));
        }
    }

    /**
     * Returns the audit log, most recent first.
     *
     * @param page the zero-based page index
     * @param size the page size
     * @return the audit log entries
     */
    @GetMapping("/audit-log")
    public ResponseEntity<ApiResponse<PaginatedResponse<AuditLogDto>>> getAuditLog(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok(ApiResponse.ok(
                adminService.getAuditLog(clampPage(page), clampSize(size))));
    }

    /** Rejects negative page indices by flooring at zero. */
    private static int clampPage(int page) {
        return Math.max(0, page);
    }

    /** Clamps the page size to the range [1, {@value #MAX_PAGE_SIZE}]. */
    private static int clampSize(int size) {
        return Math.min(Math.max(1, size), MAX_PAGE_SIZE);
    }

    /**
     * Resolves the originating client IP, preferring the first hop in {@code X-Forwarded-For}
     * (set by a trusted proxy) and falling back to the socket's remote address.
     */
    private static String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
