package com.spacebook.controller;

import com.spacebook.dto.ApiResponse;
import com.spacebook.dto.AuthResponse;
import com.spacebook.dto.UserDto;
import com.spacebook.dto.VerifyFirebaseTokenRequest;
import com.spacebook.domain.UserRole;
import com.spacebook.security.JwtTokenProvider;
import com.spacebook.service.AuthService;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    private AuthController authControllerStrict;
    private AuthController authControllerNone;
    private AuthController authControllerDefault;

    private UserDto sampleUser;
    private AuthResponse sampleAuthResponse;

    @BeforeEach
    void setUp() {
        // Default: cookieSecure=false, sameSite=Strict
        authControllerDefault = new AuthController(authService, jwtTokenProvider, false, "Strict");
        // cookieSecure=false, sameSite=None → secure must be forced true
        authControllerNone = new AuthController(authService, jwtTokenProvider, false, "None");
        // cookieSecure=true, sameSite=Strict
        authControllerStrict = new AuthController(authService, jwtTokenProvider, true, "Strict");

        sampleUser = UserDto.builder()
                .id(UUID.randomUUID())
                .phone("+919876543210")
                .fullName("Arjun Sharma")
                .role(UserRole.GUEST)
                .verified(true)
                .build();

        sampleAuthResponse = AuthResponse.builder()
                .accessToken("test.jwt.token")
                .refreshToken(null)
                .expiresIn(86400)
                .user(sampleUser)
                .isNewUser(false)
                .build();
    }

    // ── verifyFirebaseToken ──────────────────────────────────────────────

    @Test
    void verifyFirebaseToken_validToken_returns200WithCookie() {
        when(authService.verifyFirebaseToken("valid.token", null)).thenReturn(sampleAuthResponse);
        when(jwtTokenProvider.getExpirationMs()).thenReturn(86400000L);

        MockHttpServletResponse httpResponse = new MockHttpServletResponse();
        VerifyFirebaseTokenRequest request = new VerifyFirebaseTokenRequest("valid.token", null);

        ResponseEntity<ApiResponse<AuthResponse>> result =
                authControllerDefault.verifyFirebaseToken(request, httpResponse);

        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertNotNull(result.getBody());
        assertTrue(result.getBody().isSuccess());

        // Access token must be stripped from response body
        assertNull(result.getBody().getData().getAccessToken());
        assertNull(result.getBody().getData().getRefreshToken());

        // Set-Cookie header must be present
        String setCookie = httpResponse.getHeader("Set-Cookie");
        assertNotNull(setCookie, "Set-Cookie header must be present");
        assertTrue(setCookie.contains("sb_access_token="), "Cookie name must be sb_access_token");
        assertTrue(setCookie.contains("HttpOnly"), "Cookie must be HttpOnly");
        assertTrue(setCookie.contains("SameSite=Strict"), "Cookie SameSite must be Strict");
    }

    @Test
    void verifyFirebaseToken_invalidToken_returns400() {
        when(authService.verifyFirebaseToken(any(), any()))
                .thenThrow(new IllegalArgumentException("Invalid or expired Firebase token"));

        MockHttpServletResponse httpResponse = new MockHttpServletResponse();
        VerifyFirebaseTokenRequest request = new VerifyFirebaseTokenRequest("bad.token", null);

        ResponseEntity<ApiResponse<AuthResponse>> result =
                authControllerDefault.verifyFirebaseToken(request, httpResponse);

        assertEquals(HttpStatus.BAD_REQUEST, result.getStatusCode());
        assertNotNull(result.getBody());
        assertFalse(result.getBody().isSuccess());
        assertEquals("INVALID_TOKEN", result.getBody().getError().getCode());
    }

    @Test
    void verifyFirebaseToken_newUser_isNewUserTrueInResponse() {
        AuthResponse newUserResponse = AuthResponse.builder()
                .accessToken("new.jwt.token")
                .expiresIn(86400)
                .user(sampleUser)
                .isNewUser(true)
                .build();
        when(authService.verifyFirebaseToken("new.firebase.token", "Priya Patel")).thenReturn(newUserResponse);
        when(jwtTokenProvider.getExpirationMs()).thenReturn(86400000L);

        MockHttpServletResponse httpResponse = new MockHttpServletResponse();
        VerifyFirebaseTokenRequest request = new VerifyFirebaseTokenRequest("new.firebase.token", "Priya Patel");

        ResponseEntity<ApiResponse<AuthResponse>> result =
                authControllerDefault.verifyFirebaseToken(request, httpResponse);

        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertTrue(result.getBody().getData().isNewUser());
    }

    @Test
    void verifyFirebaseToken_sameSiteNone_cookieIsSecure() {
        when(authService.verifyFirebaseToken("valid.token", null)).thenReturn(sampleAuthResponse);
        when(jwtTokenProvider.getExpirationMs()).thenReturn(86400000L);

        MockHttpServletResponse httpResponse = new MockHttpServletResponse();
        VerifyFirebaseTokenRequest request = new VerifyFirebaseTokenRequest("valid.token", null);

        authControllerNone.verifyFirebaseToken(request, httpResponse);

        String setCookie = httpResponse.getHeader("Set-Cookie");
        assertNotNull(setCookie);
        assertTrue(setCookie.contains("Secure"), "SameSite=None must force Secure attribute");
        assertTrue(setCookie.contains("SameSite=None"), "SameSite attribute must be None");
    }

    @Test
    void verifyFirebaseToken_cookieSecureTrue_cookieIsSecure() {
        when(authService.verifyFirebaseToken("valid.token", null)).thenReturn(sampleAuthResponse);
        when(jwtTokenProvider.getExpirationMs()).thenReturn(86400000L);

        MockHttpServletResponse httpResponse = new MockHttpServletResponse();
        VerifyFirebaseTokenRequest request = new VerifyFirebaseTokenRequest("valid.token", null);

        authControllerStrict.verifyFirebaseToken(request, httpResponse);

        String setCookie = httpResponse.getHeader("Set-Cookie");
        assertNotNull(setCookie);
        assertTrue(setCookie.contains("Secure"), "cookieSecure=true must include Secure attribute");
    }

    @Test
    void verifyFirebaseToken_cookieMaxAge_matchesJwtExpiration() {
        when(authService.verifyFirebaseToken("valid.token", null)).thenReturn(sampleAuthResponse);
        when(jwtTokenProvider.getExpirationMs()).thenReturn(7200000L); // 2 hours = 7200 seconds

        MockHttpServletResponse httpResponse = new MockHttpServletResponse();
        VerifyFirebaseTokenRequest request = new VerifyFirebaseTokenRequest("valid.token", null);

        authControllerDefault.verifyFirebaseToken(request, httpResponse);

        String setCookie = httpResponse.getHeader("Set-Cookie");
        assertNotNull(setCookie);
        assertTrue(setCookie.contains("Max-Age=7200"), "Max-Age must equal JWT expiration in seconds");
    }

    @Test
    void verifyFirebaseToken_cookiePath_isRoot() {
        when(authService.verifyFirebaseToken("valid.token", null)).thenReturn(sampleAuthResponse);
        when(jwtTokenProvider.getExpirationMs()).thenReturn(86400000L);

        MockHttpServletResponse httpResponse = new MockHttpServletResponse();
        VerifyFirebaseTokenRequest request = new VerifyFirebaseTokenRequest("valid.token", null);

        authControllerDefault.verifyFirebaseToken(request, httpResponse);

        String setCookie = httpResponse.getHeader("Set-Cookie");
        assertNotNull(setCookie);
        assertTrue(setCookie.contains("Path=/"), "Cookie Path must be /");
    }

    // ── logout ───────────────────────────────────────────────────────────

    @Test
    void logout_returns200WithClearedCookie() {
        MockHttpServletResponse httpResponse = new MockHttpServletResponse();

        ResponseEntity<ApiResponse<Map<String, String>>> result =
                authControllerDefault.logout(httpResponse);

        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertNotNull(result.getBody());
        assertTrue(result.getBody().isSuccess());
        assertEquals("Logged out successfully", result.getBody().getData().get("message"));

        String setCookie = httpResponse.getHeader("Set-Cookie");
        assertNotNull(setCookie, "Set-Cookie header must be present on logout");
        assertTrue(setCookie.contains("sb_access_token="), "Cookie must target sb_access_token");
        assertTrue(setCookie.contains("Max-Age=0"), "Cookie Max-Age must be 0 to expire it");
    }

    @Test
    void logout_clearedCookieIsHttpOnly() {
        MockHttpServletResponse httpResponse = new MockHttpServletResponse();
        authControllerDefault.logout(httpResponse);

        String setCookie = httpResponse.getHeader("Set-Cookie");
        assertNotNull(setCookie);
        assertTrue(setCookie.contains("HttpOnly"), "Cleared cookie must still be HttpOnly");
    }

    @Test
    void logout_sameSiteNone_clearedCookieIsSecure() {
        MockHttpServletResponse httpResponse = new MockHttpServletResponse();
        authControllerNone.logout(httpResponse);

        String setCookie = httpResponse.getHeader("Set-Cookie");
        assertNotNull(setCookie);
        assertTrue(setCookie.contains("Secure"), "SameSite=None cleared cookie must include Secure");
    }
}