package com.ksheera.promotion;

import com.ksheera.notification.NotificationRecord;
import com.ksheera.notification.NotificationService;
import com.ksheera.user.Role;
import com.ksheera.user.User;
import com.ksheera.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Map;

/** Broadcasts a promotional campaign to all opted-in customers via push + WhatsApp. */
@Service
public class PromotionBroadcastService {

    private static final Logger log = LoggerFactory.getLogger(PromotionBroadcastService.class);

    private final UserRepository users;
    private final NotificationService notifications;

    public PromotionBroadcastService(UserRepository users, NotificationService notifications) {
        this.users = users;
        this.notifications = notifications;
    }

    public int broadcast(String title, String body, String link) {
        int sent = 0;
        for (User user : users.findAll()) {
            if (user.getRole() != Role.CUSTOMER || !user.isPromoOptIn()) continue;
            notifications.notify(user, NotificationRecord.Type.PROMO, title, body, link,
                    Map.of("type", "PROMO"));
            sent++;
        }
        log.info("Broadcast promo '{}' to {} customer(s)", title, sent);
        return sent;
    }
}
