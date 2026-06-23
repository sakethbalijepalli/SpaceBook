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
    private final String cookieSameSite;

    public AuthController(AuthService authService, JwtTokenProvider jwtTokenProvider,
            @Value("${spacebook.cookie.secure:false}") boolean cookieSecure,
            @Value("${spacebook.cookie.same-site:Strict}") String cookieSameSite) {
        this.authService = authService;
        this.jwtTokenProvider = jwtTokenProvider;
        this.cookieSecure = cookieSecure;
        this.cookieSameSite = cookieSameSite;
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

            ResponseCookie cookie = buildAccessTokenCookie(
                    authResponse.getAccessToken(), jwtTokenProvider.getExpirationMs() / 1000);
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
        ResponseCookie cookie = buildAccessTokenCookie("", 0);
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
        return ResponseEntity.ok(ApiResponse.ok(Map.of("message", "Logged out successfully")));
    }

    /**
     * Builds the session cookie. SameSite is configurable because the web app and API
     * are served from different sites in production (Vercel + Railway/Render); a
     * cross-site cookie must use SameSite=None, which browsers only honour with Secure.
     */
    private ResponseCookie buildAccessTokenCookie(String value, long maxAgeSeconds) {
        boolean secure = cookieSecure || "None".equalsIgnoreCase(cookieSameSite);
        return ResponseCookie.from("sb_access_token", value)
                .httpOnly(true)
                .secure(secure)
                .sameSite(cookieSameSite)
                .path("/")
                .maxAge(maxAgeSeconds)
                .build();
    }
}
