package com.spacebook.controller;

import com.spacebook.domain.User;
import com.spacebook.dto.ApiResponse;
import com.spacebook.dto.UpdateProfileRequest;
import com.spacebook.dto.UserDto;
import com.spacebook.repository.UserRepository;
import com.spacebook.security.UserPrincipal;
import com.spacebook.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * REST endpoints for retrieving and updating the authenticated user's profile.
 */
@RestController
@RequestMapping("/users")
public class UserController {

    private final UserService userService;
    private final UserRepository userRepository;

    /**
     * Creates a user controller with the required user dependencies.
     */
    public UserController(UserService userService, UserRepository userRepository) {
        this.userService = userService;
        this.userRepository = userRepository;
    }

    /**
     * Retrieves the authenticated user's profile.
     *
     * @param userPrincipal the authenticated user principal
     * @return the current user's profile wrapped in an API response, or a 401 response when no principal is present
     */
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserDto>> getProfile(
            @AuthenticationPrincipal UserPrincipal userPrincipal) {
        if (userPrincipal == null) return ResponseEntity.status(401).build();
        User user = userRepository.findById(userPrincipal.getId())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        return ResponseEntity.ok(ApiResponse.ok(userService.getProfile(user)));
    }

    /**
     * Updates the authenticated user's profile.
     *
     * @param userPrincipal the authenticated user
     * @param request the profile update request
     * @return a response containing the updated user profile, or an unauthorized response if no user is authenticated
     */
    @PutMapping("/me")
    public ResponseEntity<ApiResponse<UserDto>> updateProfile(
            @AuthenticationPrincipal UserPrincipal userPrincipal,
            @Valid @RequestBody UpdateProfileRequest request) {
        if (userPrincipal == null) return ResponseEntity.status(401).build();
        User user = userRepository.findById(userPrincipal.getId())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        return ResponseEntity.ok(ApiResponse.ok(userService.updateProfile(user, request)));
    }
}
