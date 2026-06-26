package com.spacebook.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload for updating the authenticated user's profile name and email.
 */
public record UpdateProfileRequest(
        @NotBlank @Size(max = 100) String fullName,
        @Email @Size(max = 100) String email
) {}
