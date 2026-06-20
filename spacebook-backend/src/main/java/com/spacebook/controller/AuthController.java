package com.spacebook.controller;

import com.spacebook.dto.ApiResponse;
import com.spacebook.dto.AuthResponse;
import com.spacebook.dto.VerifyFirebaseTokenRequest;
import com.spacebook.security.JwtTokenProvider;
import com.spacebook.service.AuthService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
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
    private final boolean cookieSecure;

    public AuthController(AuthService authService, JwtTokenProvider jwtTokenProvider,
            @Value("${spacebook.cookie.secure:false}") boolean cookieSecure) {
        this.authService = authService;
        this.jwtTokenProvider = jwtTokenProvider;
        this.cookieSecure = cookieSecure;
    }

    @PostMapping("/firebase/verify")
    public ResponseEntity<ApiResponse<AuthResponse>> verifyFirebaseToken(
            @Valid @RequestBody VerifyFirebaseTokenRequest request,
            HttpServletResponse response) {
        try {
            AuthResponse authResponse = authService.verifyFirebaseToken(
                    request.firebaseIdToken(),
                    request.fullName()
            );

            ResponseCookie cookie = ResponseCookie.from("sb_access_token", authResponse.getAccessToken())
                    .httpOnly(true)
                    .secure(cookieSecure)
                    .sameSite("Strict")
                    .path("/")
                    .maxAge(jwtTokenProvider.getExpirationMs() / 1000)
                    .build();
            response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());

            authResponse.setAccessToken(null);
            authResponse.setRefreshToken(null);

            return ResponseEntity.ok(ApiResponse.ok(authResponse));
        } catch (IllegalArgumentException ex) {
            return ResponseEntity.badRequest().body(ApiResponse.error("INVALID_TOKEN", ex.getMessage()));
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Map<String, String>>> logout(HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from("sb_access_token", "")
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite("Strict")
                .path("/")
                .maxAge(0)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        return ResponseEntity.ok(ApiResponse.ok(Map.of("message", "Logged out successfully")));
    }
}
