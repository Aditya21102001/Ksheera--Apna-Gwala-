package com.ksheera.subscription;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface SubscriptionRepository extends JpaRepository<Subscription, UUID> {

    List<Subscription> findByCustomerIdOrderByCreatedAtDesc(UUID customerId);

    List<Subscription> findByStatusAndNextDeliveryDateLessThanEqual(Subscription.Status status, LocalDate date);
}
