package com.spacebook.controller;

import com.spacebook.dto.ApiResponse;
import com.spacebook.dto.AuthResponse;
import com.spacebook.dto.SendOtpRequest;
import com.spacebook.dto.VerifyOtpRequest;
import com.spacebook.security.JwtTokenProvider;
import com.spacebook.service.AuthService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;
    private final JwtTokenProvider jwtTokenProvider;

    public AuthController(AuthService authService, JwtTokenProvider jwtTokenProvider) {
        this.authService = authService;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @PostMapping("/otp/send")
    public ResponseEntity<ApiResponse<Map<String, String>>> sendOtp(@Valid @RequestBody SendOtpRequest request) {
        authService.sendOtp(request.getPhone());
        return ResponseEntity.ok(ApiResponse.ok(Map.of("message", "OTP sent successfully")));
    }

    @PostMapping("/otp/verify")
    public ResponseEntity<ApiResponse<AuthResponse>> verifyOtp(
            @Valid @RequestBody VerifyOtpRequest request,
            HttpServletResponse response) {
        try {
            AuthResponse authResponse = authService.verifyOtp(
                    request.getPhone(),
                    request.getOtp(),
                    request.getFullName()
            );

            ResponseCookie cookie = ResponseCookie.from("sb_access_token", authResponse.getAccessToken())
                    .httpOnly(true)
                    .secure(true)
                    .sameSite("Strict")
                    .path("/")
                    .maxAge(jwtTokenProvider.getExpirationMs() / 1000)
                    .build();
            response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());

            authResponse.setAccessToken(null);
            authResponse.setToken(null);
            authResponse.setRefreshToken(null);

            return ResponseEntity.ok(ApiResponse.ok(authResponse));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(ApiResponse.error("INVALID_OTP", ex.getMessage()));
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Map<String, String>>> logout(HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from("sb_access_token", "")
                .httpOnly(true)
                .secure(true)
                .sameSite("Strict")
                .path("/")
                .maxAge(0)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        return ResponseEntity.ok(ApiResponse.ok(Map.of("message", "Logged out successfully")));
    }
}
