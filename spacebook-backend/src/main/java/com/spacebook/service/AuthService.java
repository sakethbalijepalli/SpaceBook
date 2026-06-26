package com.spacebook.service;

import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;
import com.spacebook.domain.User;
import com.spacebook.domain.UserRole;
import com.spacebook.dto.AuthResponse;
import com.spacebook.dto.UserDto;
import com.spacebook.repository.UserRepository;
import com.spacebook.security.FirebaseAuthWrapper;
import com.spacebook.security.JwtTokenProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

/**
 * Authenticates users via Firebase tokens, provisioning accounts and issuing application JWTs.
 */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final FirebaseAuthWrapper firebaseAuthWrapper;
    private final JwtTokenProvider jwtTokenProvider;

    /**
     * Creates an authentication service with the required dependencies.
     */
    public AuthService(UserRepository userRepository, FirebaseAuthWrapper firebaseAuthWrapper, JwtTokenProvider jwtTokenProvider) {
        this.userRepository = userRepository;
        this.firebaseAuthWrapper = firebaseAuthWrapper;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    /**
     * Verifies a Firebase ID token and returns an authentication response for the associated user.
     *
     * @param firebaseIdToken the Firebase ID token to verify
     * @param fullName the name to use when creating a new user
     * @return the authentication response containing the access token, user details, expiration time, and new-user flag
     * @throws IllegalArgumentException if the token is invalid, expired, or does not contain a phone number
     */
    @Transactional
    public AuthResponse verifyFirebaseToken(String firebaseIdToken, String fullName) {
        FirebaseToken decoded;
        try {
            decoded = firebaseAuthWrapper.verifyIdToken(firebaseIdToken);
        } catch (FirebaseAuthException ex) {
            throw new IllegalArgumentException("Invalid or expired Firebase token");
        }

        String phone = (String) decoded.getClaims().get("phone_number");
        if (phone == null || phone.isBlank()) {
            throw new IllegalArgumentException("Firebase token does not contain a phone number");
        }

        Optional<User> existingUser = userRepository.findByPhone(phone);
        boolean isNewUser = existingUser.isEmpty();
        User user;

        if (isNewUser) {
            String resolvedName = (fullName != null && !fullName.trim().isEmpty()) ? fullName : "Guest User";
            user = new User();
            user.setPhone(phone);
            user.setFullName(resolvedName);
            user.setRole(UserRole.GUEST);
            user.setVerified(true);
            user = userRepository.save(user);
        } else {
            user = existingUser.get();
            if (!user.isVerified()) {
                user.setVerified(true);
                user = userRepository.save(user);
            }
        }

        String token = jwtTokenProvider.generateToken(user.getPhone(), user.getId(), user.getRole().name());

        UserDto userDto = UserDto.builder()
                .id(user.getId())
                .phone(user.getPhone())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .role(user.getRole())
                .verified(user.isVerified())
                .avatarUrl(user.getAvatarUrl())
                .build();

        return AuthResponse.builder()
                .accessToken(token)
                .refreshToken(null)
                .expiresIn(jwtTokenProvider.getExpirationMs() / 1000)
                .user(userDto)
                .isNewUser(isNewUser)
                .build();
    }
}
