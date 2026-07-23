package com.spacebook.controller;

import com.spacebook.domain.User;
import com.spacebook.dto.*;
import com.spacebook.repository.UserRepository;
import com.spacebook.security.UserPrincipal;
import com.spacebook.service.FavoriteService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/favorites")
public class FavoriteController {

    private final FavoriteService favoriteService;
    private final UserRepository userRepository;

    public FavoriteController(FavoriteService favoriteService, UserRepository userRepository) {
        this.favoriteService = favoriteService;
        this.userRepository = userRepository;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PaginatedResponse<FavoriteDto>>> getFavorites(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal UserPrincipal userPrincipal
    ) {
        if (userPrincipal == null) {
            return ResponseEntity.status(401).build();
        }
        User user = userRepository.findById(userPrincipal.getId())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        PaginatedResponse<FavoriteDto> response = favoriteService.getFavorites(user, page, size);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @GetMapping("/ids")
    public ResponseEntity<ApiResponse<List<UUID>>> getFavoriteIds(
            @AuthenticationPrincipal UserPrincipal userPrincipal
    ) {
        if (userPrincipal == null) {
            return ResponseEntity.status(401).build();
        }
        User user = userRepository.findById(userPrincipal.getId())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        List<UUID> ids = favoriteService.getFavoriteSpaceIds(user);
        return ResponseEntity.ok(ApiResponse.ok(ids));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<FavoriteDto>> addFavorite(
            @Valid @RequestBody AddFavoriteRequest request,
            @AuthenticationPrincipal UserPrincipal userPrincipal
    ) {
        if (userPrincipal == null) {
            return ResponseEntity.status(401).build();
        }
        User user = userRepository.findById(userPrincipal.getId())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        try {
            FavoriteDto favorite = favoriteService.addFavorite(user, request.getSpaceId());
            return ResponseEntity.ok(ApiResponse.ok(favorite));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(ApiResponse.error("BAD_REQUEST", ex.getMessage()));
        }
    }

    @DeleteMapping("/{spaceId}")
    public ResponseEntity<ApiResponse<Void>> removeFavorite(
            @PathVariable UUID spaceId,
            @AuthenticationPrincipal UserPrincipal userPrincipal
    ) {
        if (userPrincipal == null) {
            return ResponseEntity.status(401).build();
        }
        User user = userRepository.findById(userPrincipal.getId())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        try {
            favoriteService.removeFavorite(user, spaceId);
            return ResponseEntity.ok(ApiResponse.ok(null));
        } catch (Exception ex) {
            return ResponseEntity.badRequest().body(ApiResponse.error("BAD_REQUEST", ex.getMessage()));
        }
    }
}
