package com.spacebook.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class VerifyFirebaseTokenRequestTest {

    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    // ── record accessor ──────────────────────────────────────────────────

    @Test
    void constructor_fieldsAccessibleByName() {
        VerifyFirebaseTokenRequest req = new VerifyFirebaseTokenRequest("firebase.id.token", "Priya Patel");
        assertEquals("firebase.id.token", req.firebaseIdToken());
        assertEquals("Priya Patel", req.fullName());
    }

    @Test
    void constructor_nullFullName_allowedForExistingUsers() {
        VerifyFirebaseTokenRequest req = new VerifyFirebaseTokenRequest("firebase.id.token", null);
        assertNull(req.fullName(), "fullName is optional — null must be allowed");
    }

    // ── @NotBlank on firebaseIdToken ─────────────────────────────────────

    @Test
    void validate_validRequest_noViolations() {
        VerifyFirebaseTokenRequest req = new VerifyFirebaseTokenRequest("firebase.id.token", "Arjun");
        Set<ConstraintViolation<VerifyFirebaseTokenRequest>> violations = validator.validate(req);
        assertTrue(violations.isEmpty(), "No violations expected for a valid request");
    }

    @Test
    void validate_blankFirebaseIdToken_hasViolation() {
        VerifyFirebaseTokenRequest req = new VerifyFirebaseTokenRequest("   ", "Arjun");
        Set<ConstraintViolation<VerifyFirebaseTokenRequest>> violations = validator.validate(req);
        assertFalse(violations.isEmpty(), "Blank firebaseIdToken must produce a validation violation");
        assertTrue(violations.stream()
                .anyMatch(v -> "firebaseIdToken".equals(v.getPropertyPath().toString())),
                "Violation must be on firebaseIdToken");
    }

    @Test
    void validate_emptyFirebaseIdToken_hasViolation() {
        VerifyFirebaseTokenRequest req = new VerifyFirebaseTokenRequest("", "Arjun");
        Set<ConstraintViolation<VerifyFirebaseTokenRequest>> violations = validator.validate(req);
        assertFalse(violations.isEmpty(), "Empty firebaseIdToken must produce a validation violation");
    }

    @Test
    void validate_nullFirebaseIdToken_hasViolation() {
        VerifyFirebaseTokenRequest req = new VerifyFirebaseTokenRequest(null, "Arjun");
        Set<ConstraintViolation<VerifyFirebaseTokenRequest>> violations = validator.validate(req);
        assertFalse(violations.isEmpty(), "Null firebaseIdToken must produce a validation violation");
    }

    @Test
    void validate_nullFullName_noViolation() {
        // fullName has no constraint — null is acceptable for returning users
        VerifyFirebaseTokenRequest req = new VerifyFirebaseTokenRequest("firebase.id.token", null);
        Set<ConstraintViolation<VerifyFirebaseTokenRequest>> violations = validator.validate(req);
        assertTrue(violations.isEmpty(), "Null fullName must not produce a violation");
    }

    @Test
    void validate_violationMessage_mentionsFirebaseToken() {
        VerifyFirebaseTokenRequest req = new VerifyFirebaseTokenRequest(null, null);
        Set<ConstraintViolation<VerifyFirebaseTokenRequest>> violations = validator.validate(req);
        assertFalse(violations.isEmpty());
        assertTrue(violations.stream()
                        .anyMatch(v -> v.getMessage().contains("Firebase ID token")),
                "Violation message must reference 'Firebase ID token'");
    }
}