package com.ksheera.notification;

import com.ksheera.notification.channel.PushSender;
import com.ksheera.notification.channel.WhatsAppSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

/**
 * Async fan-out of a notification to external channels (FCM push + WhatsApp).
 * Runs on a separate thread so notification delivery never blocks the request.
 */
@Component
public class NotificationDispatcher {

    private final DeviceTokenRepository deviceTokens;
    private final PushSender pushSender;
    private final WhatsAppSender whatsAppSender;

    public NotificationDispatcher(DeviceTokenRepository deviceTokens, PushSender pushSender,
                                  WhatsAppSender whatsAppSender) {
        this.deviceTokens = deviceTokens;
        this.pushSender = pushSender;
        this.whatsAppSender = whatsAppSender;
    }

    @Async
    @Transactional
    public void dispatch(UUID userId, String phone, String title, String body, Map<String, String> data) {
        // 1) Web push to every registered device; prune dead tokens.
        for (DeviceToken dt : deviceTokens.findByUserId(userId)) {
            boolean stale = pushSender.send(dt.getToken(), title, body, data);
            if (stale) {
                deviceTokens.delete(dt);
            }
        }
        // 2) WhatsApp (best-effort; requires a valid session/template).
        if (phone != null && !phone.isBlank()) {
            whatsAppSender.sendText(phone, title + "\n" + body);
        }
    }
}
