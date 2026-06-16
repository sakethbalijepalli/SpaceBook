package com.spacebook.service;

import com.spacebook.domain.User;
import com.spacebook.domain.UserRole;
import com.spacebook.dto.AuthResponse;
import com.spacebook.repository.UserRepository;
import com.spacebook.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private OtpService otpService;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @InjectMocks
    private AuthService authService;

    private String testPhone;
    private String testOtp;
    private String testName;
    private User existingUser;

    @BeforeEach
    void setUp() {
        testPhone = "+919876543210";
        testOtp = "123456";
        testName = "Saketh Balijepalli";

        existingUser = User.builder()
                .id(UUID.randomUUID())
                .phone(testPhone)
                .fullName(testName)
                .role(UserRole.GUEST)
                .verified(true)
                .build();
    }

    @Test
    void sendOtp_shouldCallOtpService() {
        authService.sendOtp(testPhone);
        verify(otpService, times(1)).sendOtp(testPhone);
    }

    @Test
    void verifyOtp_invalidOtp_shouldThrowException() {
        when(otpService.verifyOtp(testPhone, "000000")).thenReturn(false);

        assertThrows(IllegalArgumentException.class, () ->
                authService.verifyOtp(testPhone, "000000", null)
        );

        verify(userRepository, never()).findByPhone(any());
    }

    @Test
    void verifyOtp_existingUser_shouldLoginSuccessfully() {
        when(otpService.verifyOtp(testPhone, testOtp)).thenReturn(true);
        when(userRepository.findByPhone(testPhone)).thenReturn(Optional.of(existingUser));
        when(jwtTokenProvider.generateToken(testPhone, existingUser.getId(), "GUEST")).thenReturn("mock_token");
        when(jwtTokenProvider.getExpirationMs()).thenReturn(86400000L);

        AuthResponse response = authService.verifyOtp(testPhone, testOtp, null);

        assertNotNull(response);
        assertEquals("mock_token", response.getAccessToken());
        assertFalse(response.isNewUser());
        assertEquals(testName, response.getUser().getFullName());

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void verifyOtp_newUser_shouldRegisterAndLogin() {
        when(otpService.verifyOtp(testPhone, testOtp)).thenReturn(true);
        when(userRepository.findByPhone(testPhone)).thenReturn(Optional.empty());

        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User u = invocation.getArgument(0);
            u.setId(UUID.randomUUID());
            return u;
        });

        when(jwtTokenProvider.generateToken(eq(testPhone), any(UUID.class), eq("GUEST"))).thenReturn("mock_new_token");
        when(jwtTokenProvider.getExpirationMs()).thenReturn(86400000L);

        AuthResponse response = authService.verifyOtp(testPhone, testOtp, testName);

        assertNotNull(response);
        assertEquals("mock_new_token", response.getAccessToken());
        assertTrue(response.isNewUser());
        assertEquals(testName, response.getUser().getFullName());
        assertEquals(UserRole.GUEST, response.getUser().getRole());

        verify(userRepository, times(1)).save(any(User.class));
    }
}
