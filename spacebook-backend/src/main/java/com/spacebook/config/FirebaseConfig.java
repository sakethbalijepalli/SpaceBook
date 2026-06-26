package com.spacebook.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Configuration
@ConditionalOnExpression("!'${spacebook.firebase.project-id:}'.isEmpty()")
public class FirebaseConfig {

    @Value("${spacebook.firebase.project-id:}")
    private String projectId;

    /**
     * Initializes the Firebase application bean.
     *
     * <p>Uses credentials from {@code FIREBASE_SERVICE_ACCOUNT_JSON} when present, otherwise falls
     * back to application default credentials, and configures the app with the injected project ID.
     *
     * @return the existing or newly initialized Firebase app
     * @throws IOException if credential loading fails
     */
    @Bean
    public FirebaseApp firebaseApp() throws IOException {
        if (!FirebaseApp.getApps().isEmpty()) {
            return FirebaseApp.getInstance();
        }

        GoogleCredentials credentials;
        String serviceAccountJson = System.getenv("FIREBASE_SERVICE_ACCOUNT_JSON");

        if (serviceAccountJson != null && !serviceAccountJson.isBlank()) {
            credentials = GoogleCredentials.fromStream(
                    new ByteArrayInputStream(serviceAccountJson.getBytes(StandardCharsets.UTF_8))
            );
        } else {
            // Falls back to GOOGLE_APPLICATION_CREDENTIALS file path or ADC
            credentials = GoogleCredentials.getApplicationDefault();
        }

        FirebaseOptions options = FirebaseOptions.builder()
                .setCredentials(credentials)
                .setProjectId(projectId)
                .build();

        return FirebaseApp.initializeApp(options);
    }
}
