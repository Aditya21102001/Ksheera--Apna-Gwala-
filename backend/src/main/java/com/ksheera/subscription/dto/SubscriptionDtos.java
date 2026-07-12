package com.ksheera.subscription.dto;

import com.ksheera.order.dto.OrderDtos.AddressRequest;
import com.ksheera.subscription.Subscription;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.UUID;

public final class SubscriptionDtos {

    private SubscriptionDtos() {}

    public record CreateSubscriptionRequest(
            @NotNull UUID productId,
            @Min(1) int quantity,
            @NotNull Subscription.Frequency frequency,
            LocalDate startDate,
            String deliverySlot,
            @NotNull @Valid AddressRequest deliveryAddress
    ) {}

    public record SubscriptionDto(
            UUID id,
            UUID productId,
            String productName,
            int quantity,
            Subscription.Frequency frequency,
            Subscription.Status status,
            LocalDate nextDeliveryDate,
            String deliverySlot
    ) {
        public static SubscriptionDto from(Subscription s) {
            return new SubscriptionDto(
                    s.getId(),
                    s.getProduct().getId(),
                    s.getProduct().getName(),
                    s.getQuantity(),
                    s.getFrequency(),
                    s.getStatus(),
                    s.getNextDeliveryDate(),
                    s.getDeliverySlot());
        }
    }
}
