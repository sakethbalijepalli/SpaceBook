package com.spacebook.security;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;
import org.springframework.stereotype.Component;

/**
 * Thin wrapper around the Firebase Admin SDK that verifies Firebase ID tokens.
 */
@Component
public class FirebaseAuthWrapper {

    /**
     * Verifies a Firebase ID token.
     *
     * @param idToken the Firebase ID token to verify
     * @return the verified Firebase token
     * @throws FirebaseAuthException if token verification fails
     */
    public FirebaseToken verifyIdToken(String idToken) throws FirebaseAuthException {
        return FirebaseAuth.getInstance().verifyIdToken(idToken);
    }
}
