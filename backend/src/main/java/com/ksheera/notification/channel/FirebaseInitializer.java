package com.ksheera.notification.channel;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.ksheera.config.AppProperties;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.FileInputStream;

/**
 * Initializes the Firebase Admin SDK if a service-account credentials file is configured.
 * When absent (e.g. local dev without Firebase), push notifications are disabled but the
 * app still boots.
 */
@Component
public class FirebaseInitializer {

    private static final Logger log = LoggerFactory.getLogger(FirebaseInitializer.class);

    private final AppProperties props;
    private boolean enabled = false;

    public FirebaseInitializer(AppProperties props) {
        this.props = props;
    }

    @PostConstruct
    void init() {
        String path = props.firebase().credentialsPath();
        if (!StringUtils.hasText(path)) {
            log.warn("Firebase credentials not configured — push notifications disabled.");
            return;
        }
        try (FileInputStream creds = new FileInputStream(path)) {
            if (FirebaseApp.getApps().isEmpty()) {
                FirebaseApp.initializeApp(FirebaseOptions.builder()
                        .setCredentials(GoogleCredentials.fromStream(creds))
                        .build());
            }
            enabled = true;
            log.info("Firebase Admin SDK initialized — push notifications enabled.");
        } catch (Exception e) {
            log.error("Failed to initialize Firebase; push notifications disabled.", e);
        }
    }

    public boolean isEnabled() {
        return enabled;
    }
}
