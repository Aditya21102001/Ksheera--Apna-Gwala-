package com.ksheera.order.dto;

import com.ksheera.order.Order;
import com.ksheera.order.OrderItem;
import com.ksheera.order.OrderStatus;
import com.ksheera.order.PaymentMethod;
import com.ksheera.payment.PaymentStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class OrderDtos {

    private OrderDtos() {}

    // ── Requests ─────────────────────────────────────────────
    public record LineItemRequest(@NotNull UUID productId, @Min(1) int quantity) {}

    public record AddressRequest(
            String line1, String line2, String city, String pincode, String landmark,
            Double latitude, Double longitude
    ) {}

    public record PlaceOrderRequest(
            @NotEmpty @Valid List<LineItemRequest> items,
            @NotNull @Valid AddressRequest deliveryAddress,
            @NotNull PaymentMethod paymentMethod,
            String deliverySlot,
            String promoCode
    ) {}

    public record TransitionRequest(@NotNull OrderStatus status, String note) {}

    // ── Responses ────────────────────────────────────────────
    public record OrderItemDto(UUID productId, String productName, BigDecimal unitPrice,
                               int quantity, BigDecimal lineTotal) {
        static OrderItemDto from(OrderItem i) {
            return new OrderItemDto(
                    i.getProduct() != null ? i.getProduct().getId() : null,
                    i.getProductName(), i.getUnitPrice(), i.getQuantity(), i.getLineTotal());
        }
    }

    public record StatusEventDto(OrderStatus status, Instant at, String note) {}

    public record OrderDto(
            UUID id,
            String orderNumber,
            OrderStatus status,
            List<OrderItemDto> items,
            AddressRequest deliveryAddress,
            String deliverySlot,
            BigDecimal subtotal,
            BigDecimal deliveryFee,
            BigDecimal discount,
            BigDecimal total,
            PaymentMethod paymentMethod,
            PaymentStatus paymentStatus,
            String razorpayOrderId,
            String appliedPromoCode,
            List<StatusEventDto> statusHistory,
            Instant createdAt
    ) {
        public static OrderDto from(Order o) {
            var addr = o.getDeliveryAddress();
            return new OrderDto(
                    o.getId(),
                    o.getOrderNumber(),
                    o.getStatus(),
                    o.getItems().stream().map(OrderItemDto::from).toList(),
                    addr == null ? null : new AddressRequest(addr.getLine1(), addr.getLine2(),
                            addr.getCity(), addr.getPincode(), addr.getLandmark(),
                            addr.getLatitude(), addr.getLongitude()),
                    o.getDeliverySlot(),
                    o.getSubtotal(), o.getDeliveryFee(), o.getDiscount(), o.getTotal(),
                    o.getPaymentMethod(), o.getPaymentStatus(),
                    o.getRazorpayOrderId(), o.getAppliedPromoCode(),
                    o.getStatusHistory().stream()
                            .map(s -> new StatusEventDto(s.getStatus(), s.getAt(), s.getNote())).toList(),
                    o.getCreatedAt());
        }
    }
}
