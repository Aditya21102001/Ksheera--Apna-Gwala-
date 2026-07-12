package com.ksheera.notification.channel;

import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.Notification;
import com.google.firebase.messaging.WebpushConfig;
import com.google.firebase.messaging.WebpushNotification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;

/** Sends web-push notifications via Firebase Cloud Messaging. */
@Component
public class PushSender {

    private static final Logger log = LoggerFactory.getLogger(PushSender.class);

    private final FirebaseInitializer firebase;

    public PushSender(FirebaseInitializer firebase) {
        this.firebase = firebase;
    }

    /** @return true if the token was invalid and should be pruned. */
    public boolean send(String token, String title, String body, Map<String, String> data) {
        if (!firebase.isEnabled()) {
            log.debug("[push:disabled] {} -> {}", title, token);
            return false;
        }
        try {
            Message message = Message.builder()
                    .setToken(token)
                    .setNotification(Notification.builder().setTitle(title).setBody(body).build())
                    .setWebpushConfig(WebpushConfig.builder()
                            .setNotification(WebpushNotification.builder()
                                    .setTitle(title).setBody(body).setIcon("/icons/icon-192.png").build())
                            .build())
                    .putAllData(data == null ? Map.of() : data)
                    .build();
            FirebaseMessaging.getInstance().send(message);
            return false;
        } catch (FirebaseMessagingException e) {
            var code = e.getMessagingErrorCode();
            // Prune ONLY when FCM says the token is truly gone. INVALID_ARGUMENT can also
            // mean a transient malformed payload, so deleting on it would drop valid tokens.
            boolean unregistered = code == com.google.firebase.messaging.MessagingErrorCode.UNREGISTERED;
            log.warn("Push failed (code={}) for token {}: {}", code, token, e.getMessage());
            return unregistered;
        }
    }
}
