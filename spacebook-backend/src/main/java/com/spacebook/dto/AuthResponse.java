package com.spacebook.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Response returned after successful authentication, carrying tokens and the authenticated user.
 */
public class AuthResponse {
    private String accessToken;
    private String refreshToken;
    private long expiresIn;
    private UserDto user;

    @JsonProperty("isNewUser")
    private boolean isNewUser;

    /**
 * Creates an empty authentication response.
 */
public AuthResponse() {}

    /**
     * Creates an authentication response with token data and the authenticated user.
     *
     * @param accessToken the access token
     * @param refreshToken the refresh token
     * @param expiresIn the access token lifetime in seconds
     * @param user the authenticated user
     * @param isNewUser whether the user was created during authentication
     */
    public AuthResponse(String accessToken, String refreshToken, long expiresIn, UserDto user, boolean isNewUser) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.expiresIn = expiresIn;
        this.user = user;
        this.isNewUser = isNewUser;
    }

    /**
 * Gets the access token.
 *
 * @return the access token
 */
public String getAccessToken() { return accessToken; }
    /**
 * Sets the access token.
 *
 * @param accessToken the access token to store
 */
public void setAccessToken(String accessToken) { this.accessToken = accessToken; }

    /**
 * Returns the refresh token.
 *
 * @return the refresh token
 */
public String getRefreshToken() { return refreshToken; }
    /**
 * Sets the refresh token.
 *
 * @param refreshToken the refresh token to set
 */
public void setRefreshToken(String refreshToken) { this.refreshToken = refreshToken; }

    public long getExpiresIn() { return expiresIn; }
    public void setExpiresIn(long expiresIn) { this.expiresIn = expiresIn; }

    /**
 * Gets the authenticated user.
 *
 * @return the authenticated user
 */
public UserDto getUser() { return user; }
    /**
 * Sets the authenticated user.
 *
 * @param user the authenticated user
 */
public void setUser(UserDto user) { this.user = user; }

    /**
     * Indicates whether the authenticated user is new.
     *
     * @return {@code true} if the user is new, {@code false} otherwise.
     */
    @JsonProperty("isNewUser")
    public boolean isNewUser() { return isNewUser; }

    /**
     * Sets whether the authenticated user is new.
     *
     * @param newUser whether the user is new
     */
    @JsonProperty("isNewUser")
    public void setNewUser(boolean newUser) { isNewUser = newUser; }

    /**
     * Creates a builder for an authentication response.
     *
     * @return a new {@code AuthResponseBuilder}
     */
    public static AuthResponseBuilder builder() {
        return new AuthResponseBuilder();
    }

    /** Fluent builder for {@link AuthResponse} instances. */
    public static class AuthResponseBuilder {
        private String accessToken;
        private String refreshToken;
        private long expiresIn;
        private UserDto user;
        private boolean isNewUser;

        /**
 * Sets the access token for the response builder.
 *
 * @param accessToken the access token to store
 * @return this builder
 */
public AuthResponseBuilder accessToken(String accessToken) { this.accessToken = accessToken; return this; }
        /**
 * Sets the refresh token for the response.
 *
 * @param refreshToken the refresh token to store
 * @return this builder
 */
public AuthResponseBuilder refreshToken(String refreshToken) { this.refreshToken = refreshToken; return this; }
        /**
 * Sets the token expiration time in seconds.
 *
 * @param expiresIn the token expiration time
 * @return this builder
 */
public AuthResponseBuilder expiresIn(long expiresIn) { this.expiresIn = expiresIn; return this; }
        /**
 * Sets the authenticated user in the response.
 *
 * @param user the user to include in the response
 * @return this builder
 */
public AuthResponseBuilder user(UserDto user) { this.user = user; return this; }
        /**
 * Sets whether the response represents a new user.
 *
 * @param isNewUser whether the authenticated user is new
 * @return this builder
 */
public AuthResponseBuilder isNewUser(boolean isNewUser) { this.isNewUser = isNewUser; return this; }

        /**
         * Builds an authentication response from the configured values.
         *
         * @return the constructed authentication response
         */
        public AuthResponse build() {
            return new AuthResponse(accessToken, refreshToken, expiresIn, user, isNewUser);
        }
    }
}
