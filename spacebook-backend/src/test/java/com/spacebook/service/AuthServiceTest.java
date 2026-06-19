package com.spacebook.service;

import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;
import com.spacebook.domain.User;
import com.spacebook.domain.UserRole;
import com.spacebook.dto.AuthResponse;
import com.spacebook.repository.UserRepository;
import com.spacebook.security.FirebaseAuthWrapper;
import com.spacebook.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;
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
    private FirebaseAuthWrapper firebaseAuthWrapper;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @InjectMocks
    private AuthService authService;

    private static final String TEST_PHONE = "+919876543210";
    private static final String TEST_NAME  = "Saketh Balijepalli";
    private static final String VALID_ID_TOKEN = "valid.firebase.id.token";

    private User existingUser;

    @BeforeEach
    void setUp() {
        existingUser = User.builder()
                .id(UUID.randomUUID())
                .phone(TEST_PHONE)
                .fullName(TEST_NAME)
                .role(UserRole.GUEST)
                .verified(true)
                .build();
    }

    @Test
    void verifyFirebaseToken_invalidToken_shouldThrowException() throws FirebaseAuthException {
        when(firebaseAuthWrapper.verifyIdToken(VALID_ID_TOKEN))
                .thenThrow(mock(FirebaseAuthException.class));

        assertThrows(IllegalArgumentException.class, () ->
                authService.verifyFirebaseToken(VALID_ID_TOKEN, null)
        );
        verify(userRepository, never()).findByPhone(any());
    }

    @Test
    void verifyFirebaseToken_tokenWithoutPhone_shouldThrowException() throws FirebaseAuthException {
        FirebaseToken tokenWithoutPhone = mock(FirebaseToken.class);
        when(tokenWithoutPhone.getClaims()).thenReturn(Map.of());
        when(firebaseAuthWrapper.verifyIdToken(VALID_ID_TOKEN)).thenReturn(tokenWithoutPhone);

        assertThrows(IllegalArgumentException.class, () ->
                authService.verifyFirebaseToken(VALID_ID_TOKEN, null)
        );
        verify(userRepository, never()).findByPhone(any());
    }

    @Test
    void verifyFirebaseToken_existingUser_shouldLoginSuccessfully() throws FirebaseAuthException {
        FirebaseToken token = mock(FirebaseToken.class);
        when(token.getClaims()).thenReturn(Map.of("phone_number", TEST_PHONE));
        when(firebaseAuthWrapper.verifyIdToken(VALID_ID_TOKEN)).thenReturn(token);
        when(userRepository.findByPhone(TEST_PHONE)).thenReturn(Optional.of(existingUser));
        when(jwtTokenProvider.generateToken(TEST_PHONE, existingUser.getId(), "GUEST")).thenReturn("mock_token");
        when(jwtTokenProvider.getExpirationMs()).thenReturn(86400000L);

        AuthResponse response = authService.verifyFirebaseToken(VALID_ID_TOKEN, null);

        assertNotNull(response);
        assertEquals("mock_token", response.getAccessToken());
        assertFalse(response.isNewUser());
        assertEquals(TEST_NAME, response.getUser().getFullName());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void verifyFirebaseToken_newUser_shouldRegisterAndLogin() throws FirebaseAuthException {
        FirebaseToken token = mock(FirebaseToken.class);
        when(token.getClaims()).thenReturn(Map.of("phone_number", TEST_PHONE));
        when(firebaseAuthWrapper.verifyIdToken(VALID_ID_TOKEN)).thenReturn(token);
        when(userRepository.findByPhone(TEST_PHONE)).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(UUID.randomUUID());
            return u;
        });
        when(jwtTokenProvider.generateToken(eq(TEST_PHONE), any(UUID.class), eq("GUEST"))).thenReturn("mock_new_token");
        when(jwtTokenProvider.getExpirationMs()).thenReturn(86400000L);

        AuthResponse response = authService.verifyFirebaseToken(VALID_ID_TOKEN, TEST_NAME);

        assertNotNull(response);
        assertEquals("mock_new_token", response.getAccessToken());
        assertTrue(response.isNewUser());
        assertEquals(TEST_NAME, response.getUser().getFullName());
        assertEquals(UserRole.GUEST, response.getUser().getRole());
        verify(userRepository, times(1)).save(any(User.class));
    }
}
