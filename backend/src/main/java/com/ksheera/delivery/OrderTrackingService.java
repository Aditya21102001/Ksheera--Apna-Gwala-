package com.ksheera.delivery;

import com.ksheera.order.OrderRepository;
import com.ksheera.order.OrderStatusChangedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Real-time order tracking over Server-Sent Events.
 * Customers subscribe to their order; status changes and delivery-agent GPS updates
 * are streamed live (Zomato-style tracking map).
 */
@Service
public class OrderTrackingService {

    private static final Logger log = LoggerFactory.getLogger(OrderTrackingService.class);
    private static final long TIMEOUT = 30 * 60 * 1000L; // 30 min

    private final Map<UUID, List<SseEmitter>> subscribers = new ConcurrentHashMap<>();
    private final OrderRepository orders;

    public OrderTrackingService(OrderRepository orders) {
        this.orders = orders;
    }

    public SseEmitter subscribe(UUID orderId) {
        SseEmitter emitter = new SseEmitter(TIMEOUT);
        subscribers.computeIfAbsent(orderId, k -> new CopyOnWriteArrayList<>()).add(emitter);
        emitter.onCompletion(() -> remove(orderId, emitter));
        emitter.onTimeout(() -> remove(orderId, emitter));
        emitter.onError(e -> remove(orderId, emitter));
        try {
            emitter.send(SseEmitter.event().name("connected").data(Map.of("orderId", orderId.toString())));
        } catch (IOException ignored) {}
        return emitter;
    }

    public void publishLocation(UUID orderId, double lat, double lng) {
        emit(orderId, "location", Map.of("lat", lat, "lng", lng));
    }

    private void emit(UUID orderId, String eventName, Object data) {
        List<SseEmitter> list = subscribers.get(orderId);
        if (list == null) return;
        for (SseEmitter emitter : list) {
            try {
                // A status change and a GPS update can race on the same emitter;
                // SseEmitter is not safe for concurrent writes, so serialize per emitter.
                synchronized (emitter) {
                    emitter.send(SseEmitter.event().name(eventName).data(data));
                }
            } catch (IOException | IllegalStateException e) {
                remove(orderId, emitter);
            }
        }
    }

    private void remove(UUID orderId, SseEmitter emitter) {
        List<SseEmitter> list = subscribers.get(orderId);
        if (list != null) list.remove(emitter);
    }

    /** Stream status changes to any subscribed tracking clients. */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onStatusChanged(OrderStatusChangedEvent event) {
        emit(event.orderId(), "status", Map.of("status", event.newStatus().name()));
    }
}
