package com.ksheera.notification;

import com.ksheera.user.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

/**
 * Central entry point for delivering a notification: persists an in-app record and
 * fans out to push + WhatsApp channels asynchronously.
 */
@Service
public class NotificationService {

    private final NotificationRecordRepository records;
    private final NotificationDispatcher dispatcher;

    public NotificationService(NotificationRecordRepository records, NotificationDispatcher dispatcher) {
        this.records = records;
        this.dispatcher = dispatcher;
    }

    @Transactional
    public void notify(User user, NotificationRecord.Type type, String title, String body,
                       String link, Map<String, String> data) {
        // Respect promo opt-out.
        if (type == NotificationRecord.Type.PROMO && !user.isPromoOptIn()) {
            return;
        }
        NotificationRecord record = new NotificationRecord();
        record.setUser(user);
        record.setType(type);
        record.setTitle(title);
        record.setBody(body);
        record.setLink(link);
        records.save(record);

        // Fan out to external channels off the request thread.
        dispatcher.dispatch(user.getId(), user.getPhone(), title, body, data == null ? Map.of() : data);
    }
}
