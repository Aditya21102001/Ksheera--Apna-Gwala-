package com.ksheera.notification;

import com.ksheera.order.Order;
import com.ksheera.order.OrderRepository;
import com.ksheera.order.OrderStatusChangedEvent;
import com.ksheera.user.User;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Turns order state changes into customer notifications (Zomato-style status updates).
 * Runs after the order transaction commits so we never notify about a rolled-back change.
 */
@Component
public class OrderNotificationListener {

    private final OrderRepository orders;
    private final NotificationService notifications;

    public OrderNotificationListener(OrderRepository orders, NotificationService notifications) {
        this.orders = orders;
        this.notifications = notifications;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onOrderStatusChanged(OrderStatusChangedEvent event) {
        Order order = orders.findById(event.orderId()).orElse(null);
        if (order == null) return;
        User customer = order.getCustomer();

        String title = "Order " + order.getOrderNumber();
        String body = event.newStatus().customerMessage();
        String link = "/orders/" + order.getId();

        notifications.notify(customer, NotificationRecord.Type.ORDER, title, body, link,
                Map.of("orderId", order.getId().toString(),
                       "status", event.newStatus().name(),
                       "type", "ORDER"));
    }
}
