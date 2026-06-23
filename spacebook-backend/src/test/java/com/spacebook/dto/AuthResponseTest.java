package com.spacebook.dto;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthResponseTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void serialize_exposesIsNewUserKey_notNewUser() throws Exception {
        AuthResponse response = AuthResponse.builder()
                .accessToken("tok")
                .refreshToken(null)
                .expiresIn(86400)
                .user(null)
                .isNewUser(true)
                .build();

        String json = objectMapper.writeValueAsString(response);

        // The frontend AuthLoginResponse type expects "isNewUser"; default Jackson naming
        // would emit "newUser" for the isNewUser() getter, which this annotation overrides.
        assertTrue(json.contains("\"isNewUser\":true"),
                "JSON must expose the flag as isNewUser; got: " + json);
        assertFalse(json.contains("\"newUser\""),
                "JSON must not expose a stray newUser key; got: " + json);
    }
}
