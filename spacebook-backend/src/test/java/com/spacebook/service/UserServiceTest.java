package com.spacebook.service;

import com.spacebook.domain.User;
import com.spacebook.domain.UserRole;
import com.spacebook.dto.UpdateProfileRequest;
import com.spacebook.dto.UserDto;
import com.spacebook.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

    private User user;

    @BeforeEach
    void setUp() {
        user = User.builder()
                .id(UUID.randomUUID())
                .phone("+919876543210")
                .fullName("Test User")
                .email("test@example.com")
                .role(UserRole.GUEST)
                .verified(true)
                .build();
    }

    @Test
    void getProfile_returnsUserDto() {
        UserDto dto = userService.getProfile(user);

        assertEquals(user.getId(), dto.getId());
        assertEquals(user.getPhone(), dto.getPhone());
        assertEquals(user.getFullName(), dto.getFullName());
        assertEquals(user.getEmail(), dto.getEmail());
        assertEquals(user.getRole(), dto.getRole());
    }

    @Test
    void updateProfile_updatesNameAndEmail() {
        UpdateProfileRequest request = new UpdateProfileRequest("New Name", "new@example.com");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserDto dto = userService.updateProfile(user, request);

        assertEquals("New Name", dto.getFullName());
        assertEquals("new@example.com", dto.getEmail());
        verify(userRepository).save(user);
    }

    @Test
    void updateProfile_allowsNullEmail() {
        UpdateProfileRequest request = new UpdateProfileRequest("New Name", null);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserDto dto = userService.updateProfile(user, request);

        assertEquals("New Name", dto.getFullName());
        assertNull(dto.getEmail());
    }
}
