package com.ksheera.delivery;

import com.ksheera.order.Order;
import com.ksheera.order.OrderRepository;
import com.ksheera.order.OrderStatus;
import com.ksheera.order.dto.OrderDtos.OrderDto;
import com.ksheera.security.JwtService;
import com.ksheera.user.Role;
import com.ksheera.user.User;
import com.ksheera.user.UserRepository;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.UUID;

import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.HttpStatus.UNAUTHORIZED;

@RestController
public class DeliveryController {

    private final OrderTrackingService tracking;
    private final OrderRepository orders;
    private final JwtService jwtService;
    private final UserRepository users;

    public DeliveryController(OrderTrackingService tracking, OrderRepository orders,
                              JwtService jwtService, UserRepository users) {
        this.tracking = tracking;
        this.orders = orders;
        this.jwtService = jwtService;
        this.users = users;
    }

    public record LocationUpdate(@NotNull Double lat, @NotNull Double lng) {}

    /**
     * Customer live-tracking stream (SSE): status changes + delivery-agent GPS.
     * The browser EventSource cannot send an Authorization header, so the access
     * token is passed as a {@code ?token=} query param and validated here, with an
     * ownership/role check to prevent leaking another customer's order + live GPS.
     */
    @GetMapping(value = "/orders/{id}/track", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter track(@PathVariable UUID id, @RequestParam(required = false) String token) {
        if (!StringUtils.hasText(token) || !jwtService.isValid(token, "access")) {
            throw new ResponseStatusException(UNAUTHORIZED, "Missing or invalid token");
        }
        UUID userId = UUID.fromString(jwtService.extractUsername(token));
        User user = users.findById(userId).filter(User::isEnabled)
                .orElseThrow(() -> new ResponseStatusException(UNAUTHORIZED, "Invalid token"));
        Order order = orders.findById(id)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Order not found"));

        boolean owner = order.getCustomer().getId().equals(user.getId());
        boolean privileged = user.getRole() == Role.ADMIN || user.getRole() == Role.DELIVERY_AGENT;
        if (!owner && !privileged) {
            throw new ResponseStatusException(FORBIDDEN, "Not your order");
        }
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
