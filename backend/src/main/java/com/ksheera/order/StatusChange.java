package com.ksheera.order;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** One entry in an order's status timeline (for Zomato-style tracking UI). */
@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class StatusChange {

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private OrderStatus status;

    @Column(name = "changed_at", nullable = false)
    private Instant at;

    @Column(name = "note")
    private String note;
}
