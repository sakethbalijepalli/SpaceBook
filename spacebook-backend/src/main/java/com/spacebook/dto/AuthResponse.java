package com.spacebook.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class AuthResponse {
    private String accessToken;
    private String refreshToken;
    private long expiresIn;
    private UserDto user;

    @JsonProperty("isNewUser")
    private boolean isNewUser;

    public AuthResponse() {}

    public AuthResponse(String accessToken, String refreshToken, long expiresIn, UserDto user, boolean isNewUser) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.expiresIn = expiresIn;
        this.user = user;
        this.isNewUser = isNewUser;
    }

    public String getAccessToken() { return accessToken; }
    public void setAccessToken(String accessToken) { this.accessToken = accessToken; }

    public String getRefreshToken() { return refreshToken; }
    public void setRefreshToken(String refreshToken) { this.refreshToken = refreshToken; }

    public long getExpiresIn() { return expiresIn; }
    public void setExpiresIn(long expiresIn) { this.expiresIn = expiresIn; }

    public UserDto getUser() { return user; }
    public void setUser(UserDto user) { this.user = user; }

    @JsonProperty("isNewUser")
    public boolean isNewUser() { return isNewUser; }

    @JsonProperty("isNewUser")
    public void setNewUser(boolean newUser) { isNewUser = newUser; }

    public static AuthResponseBuilder builder() {
        return new AuthResponseBuilder();
    }

    public static class AuthResponseBuilder {
        private String accessToken;
        private String refreshToken;
        private long expiresIn;
        private UserDto user;
        private boolean isNewUser;

        public AuthResponseBuilder accessToken(String accessToken) { this.accessToken = accessToken; return this; }
        public AuthResponseBuilder refreshToken(String refreshToken) { this.refreshToken = refreshToken; return this; }
        public AuthResponseBuilder expiresIn(long expiresIn) { this.expiresIn = expiresIn; return this; }
        public AuthResponseBuilder user(UserDto user) { this.user = user; return this; }
        public AuthResponseBuilder isNewUser(boolean isNewUser) { this.isNewUser = isNewUser; return this; }

        public AuthResponse build() {
            return new AuthResponse(accessToken, refreshToken, expiresIn, user, isNewUser);
        }
    }
}
