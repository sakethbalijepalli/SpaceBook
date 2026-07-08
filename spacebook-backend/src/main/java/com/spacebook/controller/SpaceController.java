package com.spacebook.controller;

import com.spacebook.domain.City;
import com.spacebook.domain.SpaceCategory;
import com.spacebook.domain.User;
import com.spacebook.domain.UserRole;
import com.spacebook.dto.ApiResponse;
import com.spacebook.dto.PaginatedResponse;
import com.spacebook.dto.SpaceDto;
import com.spacebook.dto.TimeSlot;
import com.spacebook.repository.UserRepository;
import com.spacebook.security.UserPrincipal;
import com.spacebook.service.SpaceService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * REST endpoints for searching, viewing, and managing space listings.
 */
@RestController
@RequestMapping("/spaces")
public class SpaceController {

    private final SpaceService spaceService;
    private final UserRepository userRepository;

    /**
     * Creates a space controller with the required space and user dependencies.
     */
    public SpaceController(SpaceService spaceService, UserRepository userRepository) {
        this.spaceService = spaceService;
        this.userRepository = userRepository;
    }

    /**
     * Returns a paginated list of spaces that match the provided filters.
     *
     * @param city      the city to filter by
     * @param category  the space category to filter by
     * @param minGuests the minimum guest capacity to filter by
     * @param minPrice   the minimum price to filter by
     * @param maxPrice   the maximum price to filter by
     * @param sort      the sort order to apply
     * @param page      the zero-based page index
     * @param size      the number of items per page
     * @return the matching spaces wrapped in a paginated response
     */
    @GetMapping
    public ResponseEntity<ApiResponse<PaginatedResponse<SpaceDto>>> searchSpaces(
            @RequestParam(required = false) City city,
            @RequestParam(required = false) SpaceCategory category,
            @RequestParam(required = false) Integer minGuests,
            @RequestParam(required = false) Integer minPrice,
            @RequestParam(required = false) Integer maxPrice,
            @RequestParam(required = false) String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        PaginatedResponse<SpaceDto> response = spaceService.search(
                city, category, minGuests, minPrice, maxPrice, sort, page, size
        );
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    /**
     * Returns the authenticated host's spaces.
     *
     * @param userPrincipal the authenticated user principal
     * @return a response containing the host's paginated spaces, or a 401 response if no principal
     *         is present or the principal references a user that no longer exists
     */
    @GetMapping("/mine")
    public ResponseEntity<ApiResponse<PaginatedResponse<SpaceDto>>> getMySpaces(
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        if (userPrincipal == null) return ResponseEntity.status(401).build();
        Optional<User> host = userRepository.findById(userPrincipal.getId());
        if (host.isEmpty()) return ResponseEntity.status(401).build();
        return ResponseEntity.ok(ApiResponse.ok(spaceService.getHostSpaces(host.get())));
    }

    /**
     * Retrieves a space by its identifier, applying the approval visibility gate.
     *
     * <p>Approved listings are public. A pending listing is visible only to its owning host and to
     * admins; for anyone else it returns HTTP 404 so its existence is not disclosed.
     *
     * @param  id            the space identifier
     * @param  userPrincipal the authenticated principal, or {@code null} for an anonymous request
     * @return               the requested space, or HTTP 404 if it does not exist or is not visible
     */
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<SpaceDto>> getSpaceById(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        UUID viewerId = userPrincipal != null ? userPrincipal.getId() : null;
        boolean isAdmin = userPrincipal != null && userPrincipal.getRole() == UserRole.ADMIN;
        try {
            SpaceDto space = spaceService.getVisibleById(id, viewerId, isAdmin);
            return ResponseEntity.ok(ApiResponse.ok(space));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Returns the hourly availability slots for a space on a given date.
     *
     * @param id   the space identifier
     * @param date the date to check availability for
     * @return the availability slots, or a 400 response if the request is invalid
     */
    @GetMapping("/{id}/availability")
    public ResponseEntity<ApiResponse<List<TimeSlot>>> getSpaceAvailability(
            @PathVariable UUID id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        try {
            List<TimeSlot> slots = spaceService.getAvailability(id, date);
            return ResponseEntity.ok(ApiResponse.ok(slots));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(ApiResponse.error("BAD_REQUEST", ex.getMessage()));
        }
    }

    /**
     * Creates a new space owned by the authenticated host.
     *
     * @param dto           the space details to create
     * @param userPrincipal the authenticated host principal
     * @return the created space, or a 401 response if no principal is present
     */
    @PostMapping
    public ResponseEntity<ApiResponse<SpaceDto>> createSpace(
            @Valid @RequestBody SpaceDto dto,
            @AuthenticationPrincipal UserPrincipal userPrincipal
    ) {
        if (userPrincipal == null) {
            return ResponseEntity.status(401).build();
        }
        User host = userRepository.findById(userPrincipal.getId())
                .orElseThrow(() -> new IllegalArgumentException("Host user not found"));

        SpaceDto created = spaceService.createSpace(dto, host);
        return ResponseEntity.ok(ApiResponse.ok(created));
    }

    /**
     * Updates an existing space owned by the authenticated host.
     *
     * @param id            the space identifier
     * @param dto           the updated space details
     * @param userPrincipal the authenticated host principal
     * @return the updated space, a 401 response if no principal is present, or a 400 response on failure
     */
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<SpaceDto>> updateSpace(
            @PathVariable UUID id,
            @Valid @RequestBody SpaceDto dto,
            @AuthenticationPrincipal UserPrincipal userPrincipal
    ) {
        if (userPrincipal == null) {
            return ResponseEntity.status(401).build();
        }
        User host = userRepository.findById(userPrincipal.getId())
                .orElseThrow(() -> new IllegalArgumentException("Host user not found"));

        try {
            SpaceDto updated = spaceService.updateSpace(id, dto, host);
            return ResponseEntity.ok(ApiResponse.ok(updated));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(ApiResponse.error("BAD_REQUEST", ex.getMessage()));
        }
    }

    /**
     * Deletes a space owned by the authenticated host.
     *
     * @param id            the space identifier
     * @param userPrincipal the authenticated host principal
     * @return an empty success response, a 401 response if no principal is present, or a 400 response on failure
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteSpace(
            @PathVariable UUID id,
            @AuthenticationPrincipal UserPrincipal userPrincipal
    ) {
        if (userPrincipal == null) {
            return ResponseEntity.status(401).build();
        }
        User host = userRepository.findById(userPrincipal.getId())
                .orElseThrow(() -> new IllegalArgumentException("Host user not found"));

        try {
            spaceService.deleteSpace(id, host);
            return ResponseEntity.ok(ApiResponse.ok(null));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(ApiResponse.error("BAD_REQUEST", ex.getMessage()));
        }
    }
}
