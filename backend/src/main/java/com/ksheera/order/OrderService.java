package com.ksheera.order;

import com.ksheera.catalog.Product;
import com.ksheera.catalog.ProductRepository;
import com.ksheera.order.dto.OrderDtos.AddressRequest;
import com.ksheera.order.dto.OrderDtos.LineItemRequest;
import com.ksheera.order.dto.OrderDtos.PlaceOrderRequest;
import com.ksheera.payment.PaymentStatus;
import com.ksheera.promotion.PromotionService;
import com.ksheera.user.User;
import com.ksheera.user.UserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
public class OrderService {

    private static final BigDecimal FREE_DELIVERY_THRESHOLD = new BigDecimal("300");
    private static final BigDecimal DELIVERY_FEE = new BigDecimal("25");
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyyMMdd").withZone(ZoneOffset.UTC);

    private final OrderRepository orders;
    private final ProductRepository products;
    private final UserRepository users;
    private final PromotionService promotions;
    private final ApplicationEventPublisher events;

    public OrderService(OrderRepository orders, ProductRepository products, UserRepository users,
                        PromotionService promotions, ApplicationEventPublisher events) {
        this.orders = orders;
        this.products = products;
        this.users = users;
        this.promotions = promotions;
        this.events = events;
    }

    @Transactional
    public Order placeOrder(User customer, PlaceOrderRequest req) {
        Order order = new Order();
        order.setCustomer(customer);
        order.setOrderNumber(generateOrderNumber());
        order.setDeliveryAddress(toEntity(req.deliveryAddress()));
        order.setDeliverySlot(req.deliverySlot());
        order.setPaymentMethod(req.paymentMethod());

        BigDecimal subtotal = BigDecimal.ZERO;
        for (LineItemRequest line : req.items()) {
            Product product = products.findById(line.productId())
                    .filter(Product::isActive)
                    .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Product unavailable: " + line.productId()));
            if (product.getStockQuantity() != null && product.getStockQuantity() < line.quantity()) {
                throw new IllegalStateException("Not enough stock for " + product.getName());
            }
            OrderItem item = new OrderItem();
            item.setProduct(product);
            item.setProductName(product.getName());
            item.setUnitPrice(product.getPrice());
            item.setQuantity(line.quantity());
            item.setLineTotal(product.getPrice().multiply(BigDecimal.valueOf(line.quantity())));
            order.addItem(item);
            subtotal = subtotal.add(item.getLineTotal());

            if (product.getStockQuantity() != null) {
                product.setStockQuantity(product.getStockQuantity() - line.quantity());
            }
        }

        // Promo
        BigDecimal discount = BigDecimal.ZERO;
        if (StringUtils.hasText(req.promoCode())) {
            var d = promotions.evaluate(req.promoCode(), subtotal);
            discount = d.amount();
            order.setAppliedPromoCode(d.code());
        }

        BigDecimal deliveryFee = subtotal.subtract(discount).compareTo(FREE_DELIVERY_THRESHOLD) >= 0
                ? BigDecimal.ZERO : DELIVERY_FEE;

        order.setSubtotal(subtotal);
        order.setDiscount(discount);
        order.setDeliveryFee(deliveryFee);
        order.setTotal(subtotal.subtract(discount).add(deliveryFee));

        order.setPaymentStatus(req.paymentMethod() == PaymentMethod.COD
                ? PaymentStatus.COD_PENDING : PaymentStatus.PENDING);

        order.recordStatus(OrderStatus.PLACED, "Order placed", Instant.now());
        orders.save(order);

        if (StringUtils.hasText(order.getAppliedPromoCode())) {
            promotions.recordRedemption(order.getAppliedPromoCode());
        }

        events.publishEvent(new OrderStatusChangedEvent(order.getId(), null, OrderStatus.PLACED));
        return order;
    }

    @Transactional
    public Order transition(UUID orderId, OrderStatus target, String note) {
        Order order = require(orderId);
        OrderStatus previous = order.getStatus();
        if (!previous.canTransitionTo(target)) {
            throw new IllegalStateException("Cannot move order from " + previous + " to " + target);
        }
        order.recordStatus(target, note, Instant.now());
        if (target == OrderStatus.DELIVERED && order.getPaymentMethod() == PaymentMethod.COD) {
            order.setPaymentStatus(PaymentStatus.PAID);
        }
        // Return reserved stock to inventory when an order is cancelled.
        if (target == OrderStatus.CANCELLED) {
            restoreStock(order);
        }
        events.publishEvent(new OrderStatusChangedEvent(order.getId(), previous, target));
        return order;
    }

    private void restoreStock(Order order) {
        for (OrderItem item : order.getItems()) {
            Product product = item.getProduct();
            if (product != null && product.getStockQuantity() != null) {
                product.setStockQuantity(product.getStockQuantity() + item.getQuantity());
            }
        }
    }

    @Transactional
    public Order cancelByCustomer(UUID orderId, UUID customerId) {
        Order order = require(orderId);
        if (!order.getCustomer().getId().equals(customerId)) {
            throw new ResponseStatusException(FORBIDDEN, "Not your order");
        }
        return transition(orderId, OrderStatus.CANCELLED, "Cancelled by customer");
    }

    @Transactional
    public Order assignAgent(UUID orderId, UUID agentId) {
        Order order = require(orderId);
        User agent = users.findById(agentId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Agent not found"));
        order.setDeliveryAgent(agent);
        return order;
    }

    @Transactional(readOnly = true)
    public Order require(UUID orderId) {
        return orders.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Order not found"));
    }

    @Transactional(readOnly = true)
    public List<Order> listForCustomer(UUID customerId) {
        return orders.findByCustomerIdOrderByCreatedAtDesc(customerId);
    }

    private DeliveryAddress toEntity(AddressRequest a) {
        DeliveryAddress addr = new DeliveryAddress();
        addr.setLine1(a.line1());
        addr.setLine2(a.line2());
        addr.setCity(a.city());
        addr.setPincode(a.pincode());
        addr.setLandmark(a.landmark());
        addr.setLatitude(a.latitude());
        addr.setLongitude(a.longitude());
        return addr;
    }

    private String generateOrderNumber() {
        for (int attempt = 0; attempt < 5; attempt++) {
            String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
            String number = "KSH-" + DAY.format(Instant.now()) + "-" + suffix;
            if (orders.findByOrderNumber(number).isEmpty()) {
                return number;
            }
        }
        // Astronomically unlikely — fall back to a full UUID suffix.
        return "KSH-" + DAY.format(Instant.now()) + "-" + UUID.randomUUID().toString().replace("-", "").toUpperCase();
    }
}
