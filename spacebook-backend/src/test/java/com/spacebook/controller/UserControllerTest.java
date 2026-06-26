package com.spacebook.controller;

import com.spacebook.domain.User;
import com.spacebook.domain.UserRole;
import com.spacebook.dto.ApiResponse;
import com.spacebook.dto.UpdateProfileRequest;
import com.spacebook.dto.UserDto;
import com.spacebook.repository.UserRepository;
import com.spacebook.security.UserPrincipal;
import com.spacebook.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock
    private UserService userService;

    @Mock
    private UserRepository userRepository;

    private UserController userController;

    private UUID userId;
    private User user;
    private UserPrincipal principal;
    private UserDto userDto;

    @BeforeEach
    void setUp() {
        userController = new UserController(userService, userRepository);

        userId = UUID.randomUUID();
        user = User.builder()
                .id(userId)
                .phone("+919876543210")
                .fullName("Meera Iyer")
                .email("meera@example.com")
                .role(UserRole.GUEST)
                .verified(true)
                .build();

        principal = new UserPrincipal(userId, "+919876543210", UserRole.GUEST);

        userDto = UserDto.builder()
                .id(userId)
                .phone("+919876543210")
                .fullName("Meera Iyer")
                .email("meera@example.com")
                .role(UserRole.GUEST)
                .verified(true)
                .build();
    }

    // ── GET /users/me ────────────────────────────────────────────────────

    @Test
    void getProfile_authenticatedUser_returns200WithProfile() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userService.getProfile(user)).thenReturn(userDto);

        ResponseEntity<ApiResponse<UserDto>> result = userController.getProfile(principal);

        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertNotNull(result.getBody());
        assertTrue(result.getBody().isSuccess());
        assertEquals("Meera Iyer", result.getBody().getData().getFullName());
        assertEquals("+919876543210", result.getBody().getData().getPhone());
    }

    @Test
    void getProfile_noPrincipal_returns401() {
        ResponseEntity<ApiResponse<UserDto>> result = userController.getProfile(null);

        assertEquals(HttpStatus.UNAUTHORIZED, result.getStatusCode());
        verify(userRepository, never()).findById(any());
        verify(userService, never()).getProfile(any());
    }

    @Test
    void getProfile_userNotFoundInDb_throwsException() {
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> userController.getProfile(principal));
        verify(userService, never()).getProfile(any());
    }

    @Test
    void getProfile_delegatesToUserService() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userService.getProfile(user)).thenReturn(userDto);

        userController.getProfile(principal);

        verify(userService).getProfile(user);
    }

    // ── PUT /users/me ────────────────────────────────────────────────────

    @Test
    void updateProfile_authenticatedUser_returns200WithUpdatedProfile() {
        UpdateProfileRequest request = new UpdateProfileRequest("Meera Sharma", "meera.s@example.com");
        UserDto updatedDto = UserDto.builder()
                .id(userId)
                .phone("+919876543210")
                .fullName("Meera Sharma")
                .email("meera.s@example.com")
                .role(UserRole.GUEST)
                .verified(true)
                .build();
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userService.updateProfile(user, request)).thenReturn(updatedDto);

        ResponseEntity<ApiResponse<UserDto>> result = userController.updateProfile(principal, request);

        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertNotNull(result.getBody());
        assertTrue(result.getBody().isSuccess());
        assertEquals("Meera Sharma", result.getBody().getData().getFullName());
        assertEquals("meera.s@example.com", result.getBody().getData().getEmail());
    }

    @Test
    void updateProfile_noPrincipal_returns401() {
        UpdateProfileRequest request = new UpdateProfileRequest("New Name", null);

        ResponseEntity<ApiResponse<UserDto>> result = userController.updateProfile(null, request);

        assertEquals(HttpStatus.UNAUTHORIZED, result.getStatusCode());
        verify(userRepository, never()).findById(any());
        verify(userService, never()).updateProfile(any(), any());
    }

    @Test
    void updateProfile_userNotFoundInDb_throwsException() {
        UpdateProfileRequest request = new UpdateProfileRequest("New Name", null);
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> userController.updateProfile(principal, request));
        verify(userService, never()).updateProfile(any(), any());
    }

    @Test
    void updateProfile_delegatesToUserService() {
        UpdateProfileRequest request = new UpdateProfileRequest("Updated Name", "updated@example.com");
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userService.updateProfile(user, request)).thenReturn(userDto);

        userController.updateProfile(principal, request);

        verify(userService).updateProfile(user, request);
    }

    @Test
    void updateProfile_nullEmail_handledGracefully() {
        UpdateProfileRequest request = new UpdateProfileRequest("Meera Iyer", null);
        UserDto dtoWithNullEmail = UserDto.builder()
                .id(userId)
                .fullName("Meera Iyer")
                .email(null)
                .role(UserRole.GUEST)
                .build();
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userService.updateProfile(user, request)).thenReturn(dtoWithNullEmail);

        ResponseEntity<ApiResponse<UserDto>> result = userController.updateProfile(principal, request);

        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertNull(result.getBody().getData().getEmail());
    }
}