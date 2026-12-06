
package com.careertech.service;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseToken;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
public class FirebaseAuthService {

    @Value("${firebase.project-id:careertech-ai}")
    private String projectId;

    @Value("${FIREBASE_SERVICE_ACCOUNT_JSON:}")
    private String serviceAccountJson;

    private volatile FirebaseApp firebaseApp;

    public FirebaseToken verify(String authorizationHeader) {
        if (authorizationHeader == null ||
                !authorizationHeader.startsWith("Bearer ")) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Please sign in first.");
        }

        String idToken = authorizationHeader.substring(7).trim();

        if (idToken.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, "Missing Firebase sign-in token.");
        }

        try {
            return FirebaseAuth.getInstance(getFirebaseApp())
                    .verifyIdToken(idToken);
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Your sign-in session could not be verified. Please sign in again.");
        }
    }

    public void deleteFirebaseUser(String uid) {
        try {
            FirebaseAuth.getInstance(getFirebaseApp()).deleteUser(uid);
        } catch (Exception ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "The Firebase account could not be deleted. Please retry or contact support.");
        }
    }

    private FirebaseApp getFirebaseApp() throws IOException {
        FirebaseApp current = firebaseApp;
        if (current != null) return current;

        synchronized (this) {
            if (firebaseApp != null) return firebaseApp;

            List<FirebaseApp> apps = FirebaseApp.getApps();
            if (!apps.isEmpty()) {
                firebaseApp = apps.get(0);
                return firebaseApp;
            }

            GoogleCredentials credentials;

            if (serviceAccountJson != null &&
                    !serviceAccountJson.isBlank()) {
                credentials = GoogleCredentials.fromStream(
                        new ByteArrayInputStream(
                                serviceAccountJson.getBytes(StandardCharsets.UTF_8)));
            } else {
                credentials = GoogleCredentials.getApplicationDefault();
            }

            FirebaseOptions options = FirebaseOptions.builder()
                    .setCredentials(credentials)
                    .setProjectId(projectId)
                    .build();

            firebaseApp = FirebaseApp.initializeApp(options);
            return firebaseApp;
        }
    }
}
