package com.ksheera.admin;

import com.ksheera.order.OrderRepository;
import com.ksheera.order.OrderService;
import com.ksheera.order.OrderStatus;
import com.ksheera.order.dto.OrderDtos.OrderDto;
import com.ksheera.order.dto.OrderDtos.TransitionRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/admin/orders")
public class AdminOrderController {

    private final OrderRepository orders;
    private final OrderService orderService;

    public AdminOrderController(OrderRepository orders, OrderService orderService) {
        this.orders = orders;
        this.orderService = orderService;
    }

    @GetMapping
    public List<OrderDto> list(@RequestParam(required = false) OrderStatus status) {
        var result = status == null
                ? orders.findAll()
                : orders.findByStatusOrderByCreatedAtAsc(status);
        return result.stream().map(OrderDto::from).toList();
    }

    @PatchMapping("/{id}/status")
    public OrderDto transition(@PathVariable UUID id, @Valid @RequestBody TransitionRequest req) {
        return OrderDto.from(orderService.transition(id, req.status(), req.note()));
    }

    @PostMapping("/{id}/assign-agent/{agentId}")
    public OrderDto assignAgent(@PathVariable UUID id, @PathVariable UUID agentId) {
        return OrderDto.from(orderService.assignAgent(id, agentId));
    }
}
