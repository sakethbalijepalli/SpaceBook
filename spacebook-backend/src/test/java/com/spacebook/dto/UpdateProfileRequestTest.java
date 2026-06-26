package com.spacebook.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class UpdateProfileRequestTest {

    private static Validator validator;

    @BeforeAll
    static void setUpValidator() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    // ── record accessors ─────────────────────────────────────────────────

    @Test
    void constructor_fieldsAccessibleByName() {
        UpdateProfileRequest req = new UpdateProfileRequest("Meera Iyer", "meera@example.com");
        assertEquals("Meera Iyer", req.fullName());
        assertEquals("meera@example.com", req.email());
    }

    @Test
    void constructor_nullEmail_storedAsNull() {
        UpdateProfileRequest req = new UpdateProfileRequest("Meera Iyer", null);
        assertNull(req.email(), "email must be stored as null when not provided");
    }

    // ── @NotBlank on fullName ────────────────────────────────────────────

    @Test
    void validate_validRequest_noViolations() {
        UpdateProfileRequest req = new UpdateProfileRequest("Arjun Sharma", "arjun@example.com");
        Set<ConstraintViolation<UpdateProfileRequest>> violations = validator.validate(req);
        assertTrue(violations.isEmpty(), "No violations expected for a valid request");
    }

    @Test
    void validate_blankFullName_hasViolation() {
        UpdateProfileRequest req = new UpdateProfileRequest("   ", "arjun@example.com");
        Set<ConstraintViolation<UpdateProfileRequest>> violations = validator.validate(req);
        assertFalse(violations.isEmpty(), "Blank fullName must produce a violation");
        assertTrue(violations.stream()
                .anyMatch(v -> "fullName".equals(v.getPropertyPath().toString())));
    }

    @Test
    void validate_emptyFullName_hasViolation() {
        UpdateProfileRequest req = new UpdateProfileRequest("", "arjun@example.com");
        Set<ConstraintViolation<UpdateProfileRequest>> violations = validator.validate(req);
        assertFalse(violations.isEmpty(), "Empty fullName must produce a violation");
    }

    @Test
    void validate_nullFullName_hasViolation() {
        UpdateProfileRequest req = new UpdateProfileRequest(null, "arjun@example.com");
        Set<ConstraintViolation<UpdateProfileRequest>> violations = validator.validate(req);
        assertFalse(violations.isEmpty(), "Null fullName must produce a violation");
    }

    // ── @Size(max=100) on fullName ───────────────────────────────────────

    @Test
    void validate_fullNameAtMaxLength_noViolation() {
        String name100 = "A".repeat(100);
        UpdateProfileRequest req = new UpdateProfileRequest(name100, null);
        Set<ConstraintViolation<UpdateProfileRequest>> violations = validator.validate(req);
        assertTrue(violations.isEmpty(), "fullName of exactly 100 characters must be valid");
    }

    @Test
    void validate_fullNameExceedsMaxLength_hasViolation() {
        String name101 = "A".repeat(101);
        UpdateProfileRequest req = new UpdateProfileRequest(name101, null);
        Set<ConstraintViolation<UpdateProfileRequest>> violations = validator.validate(req);
        assertFalse(violations.isEmpty(), "fullName of 101 characters must violate @Size(max=100)");
        assertTrue(violations.stream()
                .anyMatch(v -> "fullName".equals(v.getPropertyPath().toString())));
    }

    // ── @Email and @Size(max=100) on email ──────────────────────────────

    @Test
    void validate_validEmail_noViolation() {
        UpdateProfileRequest req = new UpdateProfileRequest("Name", "valid@example.com");
        Set<ConstraintViolation<UpdateProfileRequest>> violations = validator.validate(req);
        assertTrue(violations.isEmpty(), "Valid email must produce no violations");
    }

    @Test
    void validate_invalidEmail_hasViolation() {
        UpdateProfileRequest req = new UpdateProfileRequest("Name", "not-an-email");
        Set<ConstraintViolation<UpdateProfileRequest>> violations = validator.validate(req);
        assertFalse(violations.isEmpty(), "Invalid email must produce a violation");
        assertTrue(violations.stream()
                .anyMatch(v -> "email".equals(v.getPropertyPath().toString())));
    }

    @Test
    void validate_nullEmail_noViolation() {
        // @Email is not @NotNull — null email must be allowed (user may not have provided one)
        UpdateProfileRequest req = new UpdateProfileRequest("Name", null);
        Set<ConstraintViolation<UpdateProfileRequest>> violations = validator.validate(req);
        assertTrue(violations.isEmpty(), "Null email must not produce a violation");
    }

    @Test
    void validate_emailExceedsMaxLength_hasViolation() {
        // build email longer than 100 chars: "aaa...@example.com"
        String longEmail = "a".repeat(90) + "@example.com"; // 102 chars total
        UpdateProfileRequest req = new UpdateProfileRequest("Name", longEmail);
        Set<ConstraintViolation<UpdateProfileRequest>> violations = validator.validate(req);
        assertFalse(violations.isEmpty(), "Email exceeding 100 chars must produce a violation");
    }
}