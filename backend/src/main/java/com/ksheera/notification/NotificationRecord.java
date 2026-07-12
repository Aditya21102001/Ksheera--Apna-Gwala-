package com.ksheera.notification;

import com.ksheera.common.BaseEntity;
import com.ksheera.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Persisted in-app notification (also delivered via push/WhatsApp). */
@Entity
@Table(name = "notifications")
@Getter
@Setter
@NoArgsConstructor
public class NotificationRecord extends BaseEntity {

    public enum Type { ORDER, PROMO, SYSTEM }

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Type type = Type.SYSTEM;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, length = 1000)
    private String body;

    /** Optional deep-link route, e.g. "/orders/{id}". */
    private String link;

    @Column(nullable = false)
    private boolean read = false;
}
