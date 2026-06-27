package com.spacebook.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.net.URI;
import java.util.Arrays;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Per-request filter that authenticates JWTs from the Authorization header or access-token cookie
 * and enforces a same-origin check on cookie-authenticated state-changing requests.
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Set<String> STATE_CHANGING_METHODS = Set.of("POST", "PUT", "PATCH", "DELETE");

    private final JwtTokenProvider tokenProvider;
    private final CustomUserDetailsService customUserDetailsService;
    private final Set<String> allowedOrigins;

    /**
     * Creates the filter with token validation, user lookup, and the configured allowed origins.
     *
     * @param allowedOriginsCsv comma-separated list of origins allowed for cookie-based requests
     */
    public JwtAuthenticationFilter(JwtTokenProvider tokenProvider,
            CustomUserDetailsService customUserDetailsService,
            @Value("${spacebook.cors.allowed-origins:http://localhost:3000}") String allowedOriginsCsv) {
        this.tokenProvider = tokenProvider;
        this.customUserDetailsService = customUserDetailsService;
        this.allowedOrigins = Arrays.stream(allowedOriginsCsv.split(","))
                .map(String::trim)
                .filter(o -> !o.isBlank())
                .collect(Collectors.toSet());
    }

    /**
     * Resolves and validates the request's JWT, populating the security context on success, after
     * rejecting cookie-authenticated state-changing requests that fail same-origin validation.
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        TokenResult token = getJwtFromRequest(request);

        // CSRF boundary: a cookie-authenticated, state-changing request must carry a same-origin
        // Origin/Referer. Header (Bearer) auth and anonymous/safe requests are exempt — a cross-site
        // page cannot set the Authorization header, and safe methods don't mutate state.
        if (token.fromCookie() && StringUtils.hasText(token.value())
                && STATE_CHANGING_METHODS.contains(request.getMethod())
                && !isRequestOriginAllowed(request)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "CSRF origin validation failed");
            return;
        }

        try {
            if (StringUtils.hasText(token.value()) && tokenProvider.validateToken(token.value())) {
                UUID userId = tokenProvider.getUserIdFromToken(token.value());

                UserDetails userDetails = customUserDetailsService.loadUserById(userId);
                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                        userDetails, null, userDetails.getAuthorities());
                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        } catch (Exception ex) {
            // Keep filter chain moving even if auth fails
        }

        filterChain.doFilter(request, response);
    }

    /**
     * Extracts a JWT from the request, preferring the {@code Authorization: Bearer} header over the
     * {@code sb_access_token} cookie.
     *
     * @param request the incoming HTTP request
     * @return the resolved token and whether it came from a cookie (never {@code null})
     */
    private TokenResult getJwtFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
            return new TokenResult(bearerToken.substring(7), false);
        }
        jakarta.servlet.http.Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (jakarta.servlet.http.Cookie cookie : cookies) {
                if ("sb_access_token".equals(cookie.getName())) {
                    return new TokenResult(cookie.getValue(), true);
                }
            }
        }
        return new TokenResult(null, false);
    }

    /**
     * Checks whether the request's origin (from the {@code Origin} header, falling back to the
     * scheme/host/port of the {@code Referer}) is in the configured allow-list.
     *
     * @param request the incoming HTTP request
     * @return {@code true} only if a same-origin value is present and allowed
     */
    private boolean isRequestOriginAllowed(HttpServletRequest request) {
        String origin = request.getHeader("Origin");
        if (!StringUtils.hasText(origin)) {
            origin = originFromReferer(request.getHeader("Referer"));
        }
        return origin != null && allowedOrigins.contains(origin);
    }

    /**
     * Derives a {@code scheme://host[:port]} origin from a Referer URL, or {@code null} if it
     * cannot be parsed.
     *
     * @param referer the Referer header value, possibly {@code null}
     * @return the normalized origin, or {@code null}
     */
    private String originFromReferer(String referer) {
        if (!StringUtils.hasText(referer)) {
            return null;
        }
        try {
            URI uri = URI.create(referer);
            if (uri.getScheme() == null || uri.getHost() == null) {
                return null;
            }
            String origin = uri.getScheme() + "://" + uri.getHost();
            if (uri.getPort() != -1) {
                origin += ":" + uri.getPort();
            }
            return origin;
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    /**
     * The resolved JWT and the source it was read from.
     *
     * @param value     the token value, or {@code null} if none was present
     * @param fromCookie {@code true} if the token came from the {@code sb_access_token} cookie
     */
    private record TokenResult(String value, boolean fromCookie) {
    }
}
