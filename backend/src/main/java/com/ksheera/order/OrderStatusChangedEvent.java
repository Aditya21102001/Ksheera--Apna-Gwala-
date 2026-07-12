package com.ksheera.order;

/**
 * Published whenever an order is created or transitions state.
 * Consumed by the notification module (push + WhatsApp) and the realtime tracker.
 *
 * @param orderId       the affected order
 * @param previousStatus null when the order was just placed
 * @param newStatus      the current status
 */
public record OrderStatusChangedEvent(
        java.util.UUID orderId,
        OrderStatus previousStatus,
        OrderStatus newStatus
) {}
