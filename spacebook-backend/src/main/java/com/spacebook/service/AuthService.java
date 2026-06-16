package com.spacebook.service;

import com.spacebook.domain.User;
import com.spacebook.domain.UserRole;
import com.spacebook.dto.AuthResponse;
import com.spacebook.dto.UserDto;
import com.spacebook.repository.UserRepository;
import com.spacebook.security.JwtTokenProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final OtpService otpService;
    private final JwtTokenProvider jwtTokenProvider;

    public AuthService(UserRepository userRepository, OtpService otpService, JwtTokenProvider jwtTokenProvider) {
        this.userRepository = userRepository;
        this.otpService = otpService;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    public void sendOtp(String phone) {
        otpService.sendOtp(phone);
    }

    @Transactional
    public AuthResponse verifyOtp(String phone, String code, String fullName) {
        boolean isValid = otpService.verifyOtp(phone, code);
        if (!isValid) {
            throw new IllegalArgumentException("Invalid or expired OTP");
        }

        Optional<User> existingUser = userRepository.findByPhone(phone);
        boolean isNewUser = existingUser.isEmpty();
        User user;

        if (isNewUser) {
            // Default name if not provided
            String resolvedName = (fullName != null && !fullName.trim().isEmpty()) ? fullName : "Guest User";
            user = new User();
            user.setPhone(phone);
            user.setFullName(resolvedName);
            user.setRole(UserRole.GUEST); // Default is GUEST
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
                .token(token)
                .refreshToken("mock_refresh_token_" + UUID.randomUUID())
                .expiresIn(jwtTokenProvider.getExpirationMs() / 1000)
                .user(userDto)
                .isNewUser(isNewUser)
                .build();
    }
}
