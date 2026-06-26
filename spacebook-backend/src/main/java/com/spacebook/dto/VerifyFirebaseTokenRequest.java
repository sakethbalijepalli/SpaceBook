package com.spacebook.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request payload carrying a Firebase ID token to verify and an optional full name for new users.
 */
public record VerifyFirebaseTokenRequest(
        @NotBlank(message = "Firebase ID token is required") String firebaseIdToken,
        String fullName
) {}
