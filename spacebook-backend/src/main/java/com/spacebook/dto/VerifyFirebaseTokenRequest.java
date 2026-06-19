package com.spacebook.dto;

import jakarta.validation.constraints.NotBlank;

public record VerifyFirebaseTokenRequest(
        @NotBlank(message = "Firebase ID token is required") String firebaseIdToken,
        String fullName
) {}
