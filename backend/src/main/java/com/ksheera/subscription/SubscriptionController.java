package com.ksheera.subscription;

import com.ksheera.subscription.dto.SubscriptionDtos.CreateSubscriptionRequest;
import com.ksheera.subscription.dto.SubscriptionDtos.SubscriptionDto;
import com.ksheera.user.User;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/subscriptions")
public class SubscriptionController {

    private final SubscriptionService service;

    public SubscriptionController(SubscriptionService service) {
        this.service = service;
    }

    @PostMapping
    public SubscriptionDto create(@AuthenticationPrincipal User user,
                                  @Valid @RequestBody CreateSubscriptionRequest req) {
        return SubscriptionDto.from(service.create(user, req));
    }

    @GetMapping
    public List<SubscriptionDto> mine(@AuthenticationPrincipal User user) {
        return service.listForCustomer(user.getId()).stream().map(SubscriptionDto::from).toList();
    }

    @PostMapping("/{id}/pause")
    public SubscriptionDto pause(@AuthenticationPrincipal User user, @PathVariable UUID id) {
        return SubscriptionDto.from(service.changeStatus(id, user.getId(), Subscription.Status.PAUSED));
    }

    @PostMapping("/{id}/resume")
    public SubscriptionDto resume(@AuthenticationPrincipal User user, @PathVariable UUID id) {
        return SubscriptionDto.from(service.changeStatus(id, user.getId(), Subscription.Status.ACTIVE));
    }

    @PostMapping("/{id}/cancel")
    public SubscriptionDto cancel(@AuthenticationPrincipal User user, @PathVariable UUID id) {
        return SubscriptionDto.from(service.changeStatus(id, user.getId(), Subscription.Status.CANCELLED));
    }
}
