package com.ksheera.order;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrderRepository extends JpaRepository<Order, UUID> {

    List<Order> findByCustomerIdOrderByCreatedAtDesc(UUID customerId);

    Optional<Order> findByOrderNumber(String orderNumber);

    Optional<Order> findByRazorpayOrderId(String razorpayOrderId);

    List<Order> findByDeliveryAgentIdAndStatus(UUID agentId, OrderStatus status);

    long countByCreatedAtBetween(Instant start, Instant end);

    List<Order> findByStatusOrderByCreatedAtAsc(OrderStatus status);
}
