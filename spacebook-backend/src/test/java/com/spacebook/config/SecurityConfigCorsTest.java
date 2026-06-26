package com.spacebook.config;

import com.spacebook.security.JwtAuthenticationFilter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for the CORS origin parsing and configuration changes in SecurityConfig.
 */
@ExtendWith(MockitoExtension.class)
class SecurityConfigCorsTest {

    @Mock
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    private SecurityConfig buildConfig(String origins) {
        return new SecurityConfig(jwtAuthenticationFilter, origins);
    }

    // ── CORS allowed origins ─────────────────────────────────────────────

    @Test
    void corsConfigurationSource_singleOrigin_parsedCorrectly() {
        SecurityConfig config = buildConfig("http://localhost:3000");
        CorsConfigurationSource source = config.corsConfigurationSource();

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/spaces");
        CorsConfiguration cors = source.getCorsConfiguration(request);

        assertNotNull(cors);
        assertEquals(List.of("http://localhost:3000"), cors.getAllowedOrigins());
    }

    @Test
    void corsConfigurationSource_multipleOrigins_allParsed() {
        SecurityConfig config = buildConfig(
                "http://localhost:3000,https://app.spacebook.in,https://staging.spacebook.in");
        CorsConfigurationSource source = config.corsConfigurationSource();

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/auth/firebase/verify");
        CorsConfiguration cors = source.getCorsConfiguration(request);

        assertNotNull(cors);
        List<String> origins = cors.getAllowedOrigins();
        assertEquals(3, origins.size());
        assertTrue(origins.contains("http://localhost:3000"));
        assertTrue(origins.contains("https://app.spacebook.in"));
        assertTrue(origins.contains("https://staging.spacebook.in"));
    }

    @Test
    void corsConfigurationSource_originsWithWhitespace_trimmed() {
        SecurityConfig config = buildConfig(
                "  http://localhost:3000 , https://app.spacebook.in  ");
        CorsConfigurationSource source = config.corsConfigurationSource();

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/spaces");
        CorsConfiguration cors = source.getCorsConfiguration(request);

        assertNotNull(cors);
        List<String> origins = cors.getAllowedOrigins();
        assertTrue(origins.contains("http://localhost:3000"), "Leading/trailing whitespace should be trimmed");
        assertTrue(origins.contains("https://app.spacebook.in"), "Leading/trailing whitespace should be trimmed");
        origins.forEach(o -> assertFalse(o.startsWith(" "), "Origin must not start with whitespace: " + o));
        origins.forEach(o -> assertFalse(o.endsWith(" "), "Origin must not end with whitespace: " + o));
    }

    @Test
    void corsConfigurationSource_blankEntriesIgnored() {
        // Trailing comma produces a blank entry
        SecurityConfig config = buildConfig("http://localhost:3000,");
        CorsConfigurationSource source = config.corsConfigurationSource();

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/spaces");
        CorsConfiguration cors = source.getCorsConfiguration(request);

        assertNotNull(cors);
        List<String> origins = cors.getAllowedOrigins();
        assertFalse(origins.contains(""), "Blank entries must be filtered out");
        assertEquals(1, origins.size());
    }

    // ── CORS cookie / credential support ────────────────────────────────

    @Test
    void corsConfigurationSource_allowCredentials_isTrue() {
        SecurityConfig config = buildConfig("http://localhost:3000");
        CorsConfigurationSource source = config.corsConfigurationSource();

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/");
        CorsConfiguration cors = source.getCorsConfiguration(request);

        assertNotNull(cors);
        assertTrue(Boolean.TRUE.equals(cors.getAllowCredentials()),
                "AllowCredentials must be true for cookie-based auth");
    }

    @Test
    void corsConfigurationSource_cookieAndSetCookieHeadersExposed() {
        SecurityConfig config = buildConfig("http://localhost:3000");
        CorsConfigurationSource source = config.corsConfigurationSource();

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/auth/logout");
        CorsConfiguration cors = source.getCorsConfiguration(request);

        assertNotNull(cors);
        List<String> exposed = cors.getExposedHeaders();
        assertTrue(exposed.contains("Set-Cookie"),
                "Set-Cookie must be in exposed headers for cookie-based auth");
        assertTrue(exposed.contains("Authorization"),
                "Authorization must remain in exposed headers");
    }

    @Test
    void corsConfigurationSource_cookieInAllowedHeaders() {
        SecurityConfig config = buildConfig("http://localhost:3000");
        CorsConfigurationSource source = config.corsConfigurationSource();

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/");
        CorsConfiguration cors = source.getCorsConfiguration(request);

        assertNotNull(cors);
        List<String> allowed = cors.getAllowedHeaders();
        assertTrue(allowed.contains("Cookie"), "Cookie must be in allowed headers");
    }

    // ── CORS allowed methods ─────────────────────────────────────────────

    @Test
    void corsConfigurationSource_allowedMethods_containsCommonVerbs() {
        SecurityConfig config = buildConfig("http://localhost:3000");
        CorsConfigurationSource source = config.corsConfigurationSource();

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/spaces");
        CorsConfiguration cors = source.getCorsConfiguration(request);

        assertNotNull(cors);
        List<String> methods = cors.getAllowedMethods();
        assertTrue(methods.contains("GET"));
        assertTrue(methods.contains("POST"));
        assertTrue(methods.contains("PUT"));
        assertTrue(methods.contains("DELETE"));
        assertTrue(methods.contains("OPTIONS"));
        assertTrue(methods.contains("PATCH"));
    }
}