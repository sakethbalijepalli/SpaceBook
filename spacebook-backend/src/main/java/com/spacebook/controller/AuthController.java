package com.spacebook.controller;

import com.spacebook.dto.ApiResponse;
import com.spacebook.dto.AuthResponse;
import com.spacebook.dto.SendOtpRequest;
import com.spacebook.dto.VerifyOtpRequest;
import com.spacebook.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/otp/send")
    public ResponseEntity<ApiResponse<Map<String, String>>> sendOtp(@Valid @RequestBody SendOtpRequest request) {
        authService.sendOtp(request.getPhone());
        return ResponseEntity.ok(ApiResponse.ok(Map.of("message", "OTP sent successfully")));
    }

    @PostMapping("/otp/verify")
    public ResponseEntity<ApiResponse<AuthResponse>> verifyOtp(@Valid @RequestBody VerifyOtpRequest request) {
        try {
            AuthResponse response = authService.verifyOtp(
                    request.getPhone(),
                    request.getOtp(),
                    request.getFullName()
            );
            return ResponseEntity.ok(ApiResponse.ok(response));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(ApiResponse.error("INVALID_OTP", ex.getMessage()));
        }
    }
}
