package com.ksheera.delivery;

import com.ksheera.order.Order;
import com.ksheera.order.OrderRepository;
import com.ksheera.order.OrderStatus;
import com.ksheera.order.dto.OrderDtos.OrderDto;
import com.ksheera.user.User;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.UUID;

@RestController
public class DeliveryController {

    private final OrderTrackingService tracking;
    private final OrderRepository orders;

    public DeliveryController(OrderTrackingService tracking, OrderRepository orders) {
        this.tracking = tracking;
        this.orders = orders;
    }

    public record LocationUpdate(@NotNull Double lat, @NotNull Double lng) {}

    /** Customer live-tracking stream (SSE): status changes + delivery-agent GPS. */
    @GetMapping(value = "/orders/{id}/track", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter track(@PathVariable UUID id) {
        return tracking.subscribe(id);
    }

    /** Delivery agent pushes their current GPS position for an order. */
    @PostMapping("/delivery/orders/{id}/location")
    @PreAuthorize("hasRole('DELIVERY_AGENT')")
    public void pushLocation(@PathVariable UUID id, @RequestBody LocationUpdate loc) {
        tracking.publishLocation(id, loc.lat(), loc.lng());
    }

    /** Orders currently assigned to the signed-in delivery agent for delivery. */
    @GetMapping("/delivery/assigned")
    @PreAuthorize("hasRole('DELIVERY_AGENT')")
    public List<OrderDto> assigned(@AuthenticationPrincipal User agent) {
        List<Order> result = orders.findByDeliveryAgentIdAndStatus(agent.getId(), OrderStatus.OUT_FOR_DELIVERY);
        return result.stream().map(OrderDto::from).toList();
    }
}
