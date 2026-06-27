package com.spacebook.service;

import com.spacebook.domain.User;
import com.spacebook.dto.UpdateProfileRequest;
import com.spacebook.dto.UserDto;
import com.spacebook.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Application service for reading and updating user profiles.
 */
@Service
public class UserService {

    private final UserRepository userRepository;

    /**
     * Creates a user service with the given repository.
     *
     * @param userRepository the repository used to persist user data
     */
    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Builds the profile view for the given user.
     *
     * @param  user the user to convert
     * @return      the user's profile data
     */
    @Transactional(readOnly = true)
    public UserDto getProfile(User user) {
        return toDto(user);
    }

    /**
     * Updates a user's profile information and returns the saved profile.
     *
     * @param user    the user to update
     * @param request the new profile values
     * @return the updated user profile
     */
    @Transactional
    public UserDto updateProfile(User user, UpdateProfileRequest request) {
        user.setFullName(request.fullName());
        user.setEmail(request.email());
        User saved = userRepository.save(user);
        return toDto(saved);
    }

    /**
     * Builds a {@link UserDto} from a {@link User}.
     *
     * @param user the source user
     * @return the populated user profile DTO
     */
    private UserDto toDto(User user) {
        return UserDto.builder()
                .id(user.getId())
                .phone(user.getPhone())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .role(user.getRole())
                .avatarUrl(user.getAvatarUrl())
                .verified(user.isVerified())
                .build();
    }
}
