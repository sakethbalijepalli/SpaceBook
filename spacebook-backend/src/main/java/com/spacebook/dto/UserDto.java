package com.spacebook.dto;

import com.spacebook.domain.UserRole;
import java.util.UUID;

public class UserDto {
    private UUID id;
    private String phone;
    private String fullName;
    private String email;
    private UserRole role;
    private String avatarUrl;
    private boolean verified;

    public UserDto() {}

    public UserDto(UUID id, String phone, String fullName, String email, UserRole role, String avatarUrl, boolean verified) {
        this.id = id;
        this.phone = phone;
        this.fullName = fullName;
        this.email = email;
        this.role = role;
        this.avatarUrl = avatarUrl;
        this.verified = verified;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public UserRole getRole() { return role; }
    public void setRole(UserRole role) { this.role = role; }

    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }

    public boolean isVerified() { return verified; }
    public void setVerified(boolean verified) { this.verified = verified; }

    public static UserDtoBuilder builder() {
        return new UserDtoBuilder();
    }

    public static class UserDtoBuilder {
        private UUID id;
        private String phone;
        private String fullName;
        private String email;
        private UserRole role;
        private String avatarUrl;
        private boolean verified;

        public UserDtoBuilder id(UUID id) { this.id = id; return this; }
        public UserDtoBuilder phone(String phone) { this.phone = phone; return this; }
        public UserDtoBuilder fullName(String fullName) { this.fullName = fullName; return this; }
        public UserDtoBuilder email(String email) { this.email = email; return this; }
        public UserDtoBuilder role(UserRole role) { this.role = role; return this; }
        public UserDtoBuilder avatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; return this; }
        public UserDtoBuilder verified(boolean verified) { this.verified = verified; return this; }

        public UserDto build() {
            return new UserDto(id, phone, fullName, email, role, avatarUrl, verified);
        }
    }
}
