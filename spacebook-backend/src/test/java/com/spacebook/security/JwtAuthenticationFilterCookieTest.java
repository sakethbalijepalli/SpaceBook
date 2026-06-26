package com.spacebook.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Tests for the cookie-based token extraction added to JwtAuthenticationFilter in this PR.
 */
@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterCookieTest {

    @Mock
    private JwtTokenProvider tokenProvider;

    @Mock
    private CustomUserDetailsService customUserDetailsService;

    @Mock
    private FilterChain filterChain;

    private JwtAuthenticationFilter filter;

    @BeforeEach
    void setUp() {
        filter = new JwtAuthenticationFilter(tokenProvider, customUserDetailsService);
        SecurityContextHolder.clearContext();
    }

    // ── cookie token extraction ──────────────────────────────────────────

    @Test
    void doFilterInternal_validTokenInCookie_authenticatesUser() throws Exception {
        String token = "valid.jwt.from.cookie";
        UUID userId = UUID.randomUUID();
        UserPrincipal principal = new UserPrincipal(userId, "+919876543210",
                com.spacebook.domain.UserRole.GUEST);

        when(tokenProvider.validateToken(token)).thenReturn(true);
        when(tokenProvider.getUserIdFromToken(token)).thenReturn(userId);
        when(customUserDetailsService.loadUserById(userId)).thenReturn(principal);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie("sb_access_token", token));
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilterInternal(request, response, filterChain);

        assertNotNull(SecurityContextHolder.getContext().getAuthentication(),
                "Authentication must be set when cookie contains a valid token");
        assertEquals("+919876543210",
                SecurityContextHolder.getContext().getAuthentication().getName());
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void doFilterInternal_noCookiesAndNoHeader_noAuthentication() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilterInternal(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication(),
                "Authentication must not be set when no token is present");
        verify(filterChain).doFilter(request, response);
        verify(tokenProvider, never()).validateToken(any());
    }

    @Test
    void doFilterInternal_unrelatedCookieOnly_noAuthentication() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie("session_id", "some-session"), new Cookie("other", "value"));
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilterInternal(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication(),
                "Authentication must not be set when sb_access_token cookie is absent");
        verify(tokenProvider, never()).validateToken(any());
    }

    @Test
    void doFilterInternal_bearerHeaderTakesPrecedenceOverCookie() throws Exception {
        String headerToken = "header.jwt.token";
        String cookieToken = "cookie.jwt.token";
        UUID userId = UUID.randomUUID();
        UserPrincipal principal = new UserPrincipal(userId, "+919999999999",
                com.spacebook.domain.UserRole.GUEST);

        when(tokenProvider.validateToken(headerToken)).thenReturn(true);
        when(tokenProvider.getUserIdFromToken(headerToken)).thenReturn(userId);
        when(customUserDetailsService.loadUserById(userId)).thenReturn(principal);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + headerToken);
        request.setCookies(new Cookie("sb_access_token", cookieToken));
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilterInternal(request, response, filterChain);

        // Should have authenticated with the header token
        assertNotNull(SecurityContextHolder.getContext().getAuthentication());
        // validateToken should have been called with headerToken, not cookieToken
        verify(tokenProvider).validateToken(headerToken);
        verify(tokenProvider, never()).validateToken(cookieToken);
    }

    @Test
    void doFilterInternal_invalidTokenInCookie_noAuthentication() throws Exception {
        String badToken = "invalid.jwt.from.cookie";
        when(tokenProvider.validateToken(badToken)).thenReturn(false);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie("sb_access_token", badToken));
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilterInternal(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication(),
                "Authentication must not be set for an invalid cookie token");
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void doFilterInternal_cookieWithMultipleCookies_findsCorrectOne() throws Exception {
        String token = "correct.jwt.token";
        UUID userId = UUID.randomUUID();
        UserPrincipal principal = new UserPrincipal(userId, "+918765432109",
                com.spacebook.domain.UserRole.HOST);

        when(tokenProvider.validateToken(token)).thenReturn(true);
        when(tokenProvider.getUserIdFromToken(token)).thenReturn(userId);
        when(customUserDetailsService.loadUserById(userId)).thenReturn(principal);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(
                new Cookie("session_id", "abc"),
                new Cookie("sb_access_token", token),
                new Cookie("tracking", "xyz")
        );
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilterInternal(request, response, filterChain);

        assertNotNull(SecurityContextHolder.getContext().getAuthentication());
        verify(tokenProvider).validateToken(token);
    }

    @Test
    void doFilterInternal_filterChainAlwaysCalled_evenOnAuthError() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie("sb_access_token", "trigger.error"));
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(tokenProvider.validateToken("trigger.error")).thenThrow(new RuntimeException("unexpected"));

        // Filter must not propagate exceptions — it silently continues
        assertDoesNotThrow(() -> filter.doFilterInternal(request, response, filterChain));
        verify(filterChain).doFilter(request, response);
    }
}