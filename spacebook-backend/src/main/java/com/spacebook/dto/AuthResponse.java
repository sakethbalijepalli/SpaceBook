package com.spacebook.dto;

public class AuthResponse {
    private String accessToken;
    private String token;
    private String refreshToken;
    private long expiresIn;
    private UserDto user;
    private boolean isNewUser;

    public AuthResponse() {}

    public AuthResponse(String accessToken, String token, String refreshToken, long expiresIn, UserDto user, boolean isNewUser) {
        this.accessToken = accessToken;
        this.token = token;
        this.refreshToken = refreshToken;
        this.expiresIn = expiresIn;
        this.user = user;
        this.isNewUser = isNewUser;
    }

    public String getAccessToken() { return accessToken; }
    public void setAccessToken(String accessToken) { this.accessToken = accessToken; }

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }

    public String getRefreshToken() { return refreshToken; }
    public void setRefreshToken(String refreshToken) { this.refreshToken = refreshToken; }

    public long getExpiresIn() { return expiresIn; }
    public void setExpiresIn(long expiresIn) { this.expiresIn = expiresIn; }

    public UserDto getUser() { return user; }
    public void setUser(UserDto user) { this.user = user; }

    public boolean isNewUser() { return isNewUser; }
    public void setNewUser(boolean newUser) { isNewUser = newUser; }

    public static AuthResponseBuilder builder() {
        return new AuthResponseBuilder();
    }

    public static class AuthResponseBuilder {
        private String accessToken;
        private String token;
        private String refreshToken;
        private long expiresIn;
        private UserDto user;
        private boolean isNewUser;

        public AuthResponseBuilder accessToken(String accessToken) { this.accessToken = accessToken; return this; }
        public AuthResponseBuilder token(String token) { this.token = token; return this; }
        public AuthResponseBuilder refreshToken(String refreshToken) { this.refreshToken = refreshToken; return this; }
        public AuthResponseBuilder expiresIn(long expiresIn) { this.expiresIn = expiresIn; return this; }
        public AuthResponseBuilder user(UserDto user) { this.user = user; return this; }
        public AuthResponseBuilder isNewUser(boolean isNewUser) { this.isNewUser = isNewUser; return this; }

        public AuthResponse build() {
            return new AuthResponse(accessToken, token, refreshToken, expiresIn, user, isNewUser);
        }
    }
}
