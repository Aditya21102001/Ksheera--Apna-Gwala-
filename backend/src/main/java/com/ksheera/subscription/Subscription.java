package com.ksheera.subscription;

import com.ksheera.catalog.Product;
import com.ksheera.common.BaseEntity;
import com.ksheera.order.DeliveryAddress;
import com.ksheera.user.User;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Column;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "subscriptions")
@Getter
@Setter
@NoArgsConstructor
public class Subscription extends BaseEntity {

    public enum Frequency { DAILY, ALTERNATE_DAYS, WEEKLY }

    public enum Status { ACTIVE, PAUSED, CANCELLED }

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private User customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false)
    private int quantity = 1;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Frequency frequency = Frequency.DAILY;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.ACTIVE;

    @Column(nullable = false)
    private LocalDate nextDeliveryDate;

    private String deliverySlot;

    @Embedded
    private DeliveryAddress deliveryAddress;

    public LocalDate advanceFrom(LocalDate date) {
        return switch (frequency) {
            case DAILY -> date.plusDays(1);
            case ALTERNATE_DAYS -> date.plusDays(2);
            case WEEKLY -> date.plusWeeks(1);
        };
    }
}
