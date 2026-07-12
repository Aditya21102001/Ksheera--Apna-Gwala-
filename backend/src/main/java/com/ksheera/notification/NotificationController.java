package com.ksheera.notification;

import com.ksheera.user.User;
import com.ksheera.user.UserRepository;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.springframework.http.HttpStatus.NOT_FOUND;

@RestController
@RequestMapping("/notifications")
public class NotificationController {

    private final DeviceTokenRepository deviceTokens;
    private final NotificationRecordRepository records;
    private final UserRepository users;

    public NotificationController(DeviceTokenRepository deviceTokens,
                                  NotificationRecordRepository records, UserRepository users) {
        this.deviceTokens = deviceTokens;
        this.records = records;
        this.users = users;
    }

    public record RegisterTokenRequest(@NotBlank String token, DeviceToken.Platform platform) {}
    public record NotificationDto(UUID id, NotificationRecord.Type type, String title, String body,
                                  String link, boolean read, Instant createdAt) {}
    public record UnreadCount(long count) {}
    public record PromoOptInRequest(boolean optIn) {}

    /** Register/refresh this browser's FCM token. */
    @PostMapping("/device-token")
    @Transactional
    public void registerToken(@AuthenticationPrincipal User user, @RequestBody RegisterTokenRequest req) {
        deviceTokens.findByToken(req.token()).ifPresentOrElse(
                existing -> existing.setUser(user),
                () -> {
                    DeviceToken dt = new DeviceToken();
                    dt.setUser(user);
                    dt.setToken(req.token());
                    dt.setPlatform(req.platform() == null ? DeviceToken.Platform.WEB : req.platform());
                    deviceTokens.save(dt);
                });
    }

    @PostMapping("/device-token/remove")
    @Transactional
    public void removeToken(@AuthenticationPrincipal User user, @RequestBody RegisterTokenRequest req) {
        // Only remove the token if it belongs to the caller (no cross-user deletion).
        deviceTokens.findByToken(req.token())
                .filter(dt -> dt.getUser().getId().equals(user.getId()))
                .ifPresent(deviceTokens::delete);
    }

    @GetMapping
    public List<NotificationDto> list(@AuthenticationPrincipal User user) {
        return records.findByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .map(r -> new NotificationDto(r.getId(), r.getType(), r.getTitle(), r.getBody(),
                        r.getLink(), r.isRead(), r.getCreatedAt()))
                .toList();
    }

    @GetMapping("/unread-count")
    public UnreadCount unreadCount(@AuthenticationPrincipal User user) {
        return new UnreadCount(records.countByUserIdAndReadFalse(user.getId()));
    }

    @PostMapping("/{id}/read")
    @Transactional
    public void markRead(@AuthenticationPrincipal User user, @PathVariable UUID id) {
        NotificationRecord record = records.findById(id)
                .filter(r -> r.getUser().getId().equals(user.getId()))
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Notification not found"));
        record.setRead(true);
    }

    @PostMapping("/promo-opt-in")
    @Transactional
    public void promoOptIn(@AuthenticationPrincipal User user, @RequestBody PromoOptInRequest req) {
        users.findById(user.getId()).ifPresent(u -> u.setPromoOptIn(req.optIn()));
    }
}
