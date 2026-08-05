package com.spacebook.util;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ClientIpTest {

    @Test
    void isValid_acceptsWellFormedIpv4() {
        assertTrue(ClientIp.isValid("203.0.113.7"));
    }

    @Test
    void isValid_acceptsWellFormedIpv6() {
        assertTrue(ClientIp.isValid("2001:db8::1"));
    }

    @Test
    void isValid_rejectsBlankOrNull() {
        assertFalse(ClientIp.isValid(null));
        assertFalse(ClientIp.isValid(""));
        assertFalse(ClientIp.isValid("   "));
    }

    @Test
    void isValid_rejectsOversizedValue() {
        String tooLong = "1".repeat(46);
        assertFalse(ClientIp.isValid(tooLong));
    }

    @Test
    void isValid_rejectsMalformedValue() {
        assertFalse(ClientIp.isValid("not-an-ip; DROP TABLE users;"));
        assertFalse(ClientIp.isValid("999.999.999.999"));
    }

    @Test
    void resolve_usesFirstForwardedForHop_whenValid() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader("X-Forwarded-For")).thenReturn("203.0.113.7, 10.0.0.1");

        assertEquals("203.0.113.7", ClientIp.resolve(request));
    }

    @Test
    void resolve_fallsBackToRemoteAddr_whenNoForwardedHeader() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader("X-Forwarded-For")).thenReturn(null);
        when(request.getRemoteAddr()).thenReturn("198.51.100.23");

        assertEquals("198.51.100.23", ClientIp.resolve(request));
    }

    @Test
    void resolve_returnsNull_whenForwardedHeaderIsMalformed() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader("X-Forwarded-For")).thenReturn("'; DROP TABLE audit_log; --");

        assertNull(ClientIp.resolve(request));
    }

    @Test
    void resolve_returnsNull_whenForwardedHeaderIsOversized() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader("X-Forwarded-For")).thenReturn("1".repeat(46));

        assertNull(ClientIp.resolve(request));
    }
}
