package com.ksheera.order;

import java.util.Set;

/**
 * Order lifecycle state machine.
 * <pre>
 * PLACED → CONFIRMED → PREPARING → OUT_FOR_DELIVERY → DELIVERED
 *   │           │           │
 *   └───────────┴───────────┴──────────→ CANCELLED
 * </pre>
 */
public enum OrderStatus {
    PLACED,
    CONFIRMED,
    PREPARING,
    OUT_FOR_DELIVERY,
    DELIVERED,
    CANCELLED;

    private static final java.util.Map<OrderStatus, Set<OrderStatus>> TRANSITIONS = java.util.Map.of(
            PLACED,           Set.of(CONFIRMED, CANCELLED),
            CONFIRMED,        Set.of(PREPARING, CANCELLED),
            PREPARING,        Set.of(OUT_FOR_DELIVERY, CANCELLED),
            OUT_FOR_DELIVERY, Set.of(DELIVERED, CANCELLED),
            DELIVERED,        Set.of(),
            CANCELLED,        Set.of()
    );

    public boolean canTransitionTo(OrderStatus target) {
        return TRANSITIONS.getOrDefault(this, Set.of()).contains(target);
    }

    public boolean isTerminal() {
        return this == DELIVERED || this == CANCELLED;
    }

    /** Customer-facing message used for push / WhatsApp notifications. */
    public String customerMessage() {
        return switch (this) {
            case PLACED -> "We've received your order! 🧾";
            case CONFIRMED -> "Your order is confirmed. 🐄";
            case PREPARING -> "Fresh from the farm — we're packing your order. 📦";
            case OUT_FOR_DELIVERY -> "Your order is out for delivery! 🛵";
            case DELIVERED -> "Delivered. Enjoy your fresh dairy! ✅";
            case CANCELLED -> "Your order has been cancelled.";
        };
    }
}
