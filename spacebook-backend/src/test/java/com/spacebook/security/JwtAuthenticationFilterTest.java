package com.spacebook.security;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collections;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    private static final String ALLOWED_ORIGIN = "http://localhost:3000";
    private static final String TOKEN = "valid.jwt.token";

    @Mock
    private JwtTokenProvider tokenProvider;

    @Mock
    private CustomUserDetailsService customUserDetailsService;

    @Mock
    private UserDetails userDetails;

    private JwtAuthenticationFilter filter() {
        return new JwtAuthenticationFilter(tokenProvider, customUserDetailsService, ALLOWED_ORIGIN);
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    private void stubValidToken() {
        UUID userId = UUID.randomUUID();
        when(tokenProvider.validateToken(TOKEN)).thenReturn(true);
        when(tokenProvider.getUserIdFromToken(TOKEN)).thenReturn(userId);
        when(customUserDetailsService.loadUserById(userId)).thenReturn(userDetails);
        doReturn(Collections.emptyList()).when(userDetails).getAuthorities();
    }

    @Test
    void cookieAuth_stateChanging_disallowedOrigin_isForbidden() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/bookings");
        request.setCookies(new Cookie("sb_access_token", TOKEN));
        request.addHeader("Origin", "https://evil.com");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter().doFilter(request, response, chain);

        assertEquals(403, response.getStatus());
        assertNull(chain.getRequest(), "filter chain must not continue on CSRF rejection");
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void cookieAuth_stateChanging_allowedOrigin_authenticates() throws Exception {
        stubValidToken();
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/bookings");
        request.setCookies(new Cookie("sb_access_token", TOKEN));
        request.addHeader("Origin", ALLOWED_ORIGIN);
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter().doFilter(request, response, chain);

        assertEquals(200, response.getStatus());
        assertNotNull(chain.getRequest(), "filter chain must continue for an allowed origin");
        assertNotNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void cookieAuth_safeMethod_disallowedOrigin_passesThrough() throws Exception {
        stubValidToken();
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/bookings");
        request.setCookies(new Cookie("sb_access_token", TOKEN));
        request.addHeader("Origin", "https://evil.com");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter().doFilter(request, response, chain);

        // GET is not state-changing, so the CSRF boundary does not apply.
        assertEquals(200, response.getStatus());
        assertNotNull(chain.getRequest());
        assertNotNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void headerAuth_stateChanging_noOrigin_passesThrough() throws Exception {
        stubValidToken();
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/bookings");
        request.addHeader("Authorization", "Bearer " + TOKEN);
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter().doFilter(request, response, chain);

        // Bearer-header auth is exempt — a cross-site page cannot set the Authorization header.
        assertEquals(200, response.getStatus());
        assertNotNull(chain.getRequest());
        assertNotNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void cookieAuth_stateChanging_missingOrigin_isForbidden() throws Exception {
        // No Origin and no Referer on a cookie-authenticated mutation -> rejected.
        MockHttpServletRequest request = new MockHttpServletRequest("DELETE", "/bookings/1");
        request.setCookies(new Cookie("sb_access_token", TOKEN));
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        // token validation is never reached; keep stubs lenient-safe by not stubbing them.
        lenient().when(tokenProvider.validateToken(TOKEN)).thenReturn(true);

        filter().doFilter(request, response, chain);

        assertEquals(403, response.getStatus());
        assertNull(chain.getRequest());
    }

    @Test
    void cookieAuth_stateChanging_allowedReferer_authenticates() throws Exception {
        // No Origin header, but a Referer whose origin is allowed -> derived origin passes.
        stubValidToken();
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/bookings");
        request.setCookies(new Cookie("sb_access_token", TOKEN));
        request.addHeader("Referer", ALLOWED_ORIGIN + "/spaces/123");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter().doFilter(request, response, chain);

        assertEquals(200, response.getStatus());
        assertNotNull(chain.getRequest());
        assertNotNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void cookieAuth_stateChanging_disallowedReferer_isForbidden() throws Exception {
        // No Origin header; the Referer's origin is not allowed -> rejected.
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/bookings");
        request.setCookies(new Cookie("sb_access_token", TOKEN));
        request.addHeader("Referer", "https://evil.com/attack");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter().doFilter(request, response, chain);

        assertEquals(403, response.getStatus());
        assertNull(chain.getRequest());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }
}
