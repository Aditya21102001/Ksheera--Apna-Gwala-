package com.ksheera.order;

import com.ksheera.order.dto.OrderDtos.OrderDto;
import com.ksheera.order.dto.OrderDtos.PlaceOrderRequest;
import com.ksheera.user.Role;
import com.ksheera.user.User;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

import static org.springframework.http.HttpStatus.FORBIDDEN;

@RestController
@RequestMapping("/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping
    public OrderDto place(@AuthenticationPrincipal User user, @Valid @RequestBody PlaceOrderRequest req) {
        return OrderDto.from(orderService.placeOrder(user, req));
    }

    @GetMapping
    public List<OrderDto> myOrders(@AuthenticationPrincipal User user) {
        return orderService.listForCustomer(user.getId()).stream().map(OrderDto::from).toList();
    }

    @GetMapping("/{id}")
    public OrderDto get(@AuthenticationPrincipal User user, @PathVariable UUID id) {
        Order order = orderService.require(id);
        boolean owner = order.getCustomer().getId().equals(user.getId());
        boolean privileged = user.getRole() == Role.ADMIN || user.getRole() == Role.DELIVERY_AGENT;
        if (!owner && !privileged) {
            throw new ResponseStatusException(FORBIDDEN, "Not your order");
        }
        return OrderDto.from(order);
    }

    @PostMapping("/{id}/cancel")
    public OrderDto cancel(@AuthenticationPrincipal User user, @PathVariable UUID id) {
        return OrderDto.from(orderService.cancelByCustomer(id, user.getId()));
    }
}
