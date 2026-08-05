package com.spacebook.util;

import jakarta.servlet.http.HttpServletRequest;
import java.util.regex.Pattern;

/**
 * Resolves and validates the originating client IP for audit logging.
 */
public final class ClientIp {

    /** Matches the {@code audit_log.ip_address} column's {@code VARCHAR(45)} limit. */
    private static final int MAX_LENGTH = 45;

    private static final Pattern IPV4 = Pattern.compile(
            "^((25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)\\.){3}(25[0-5]|2[0-4]\\d|1\\d\\d|[1-9]?\\d)$");

    private static final Pattern IPV6 = Pattern.compile(
            "^([0-9a-fA-F]{0,4}:){2,7}[0-9a-fA-F]{0,4}$");

    private ClientIp() {}

    /**
     * Resolves the originating client IP, preferring the first hop in {@code X-Forwarded-For}
     * (set by a trusted proxy) and falling back to the socket's remote address.
     *
     * @param request the HTTP request
     * @return a validated IPv4/IPv6 address string, or {@code null} if none could be resolved
     */
    public static String resolve(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        String candidate = (forwarded != null && !forwarded.isBlank())
                ? forwarded.split(",")[0].trim()
                : request.getRemoteAddr();
        return isValid(candidate) ? candidate : null;
    }

    /** Returns whether the given string is a well-formed IPv4/IPv6 address within the column length limit. */
    static boolean isValid(String candidate) {
        if (candidate == null || candidate.isBlank() || candidate.length() > MAX_LENGTH) {
            return false;
        }
        return IPV4.matcher(candidate).matches() || IPV6.matcher(candidate).matches();
    }
}
