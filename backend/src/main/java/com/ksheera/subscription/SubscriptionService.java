package com.ksheera.subscription;

import com.ksheera.catalog.Product;
import com.ksheera.catalog.ProductRepository;
import com.ksheera.order.DeliveryAddress;
import com.ksheera.order.OrderService;
import com.ksheera.order.PaymentMethod;
import com.ksheera.order.dto.OrderDtos.AddressRequest;
import com.ksheera.order.dto.OrderDtos.LineItemRequest;
import com.ksheera.order.dto.OrderDtos.PlaceOrderRequest;
import com.ksheera.subscription.dto.SubscriptionDtos.CreateSubscriptionRequest;
import com.ksheera.user.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
public class SubscriptionService {

    private static final Logger log = LoggerFactory.getLogger(SubscriptionService.class);
    private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");

    private final SubscriptionRepository subscriptions;
    private final ProductRepository products;
    private final OrderService orderService;
    private final SubscriptionService self;

    public SubscriptionService(SubscriptionRepository subscriptions, ProductRepository products,
                               OrderService orderService, @Lazy SubscriptionService self) {
        this.subscriptions = subscriptions;
        this.products = products;
        this.orderService = orderService;
        this.self = self;
    }

    @Transactional
    public Subscription create(User customer, CreateSubscriptionRequest req) {
        Product product = products.findById(req.productId())
                .filter(Product::isActive)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Product unavailable"));
        if (!product.isSubscribable()) {
            throw new IllegalArgumentException(product.getName() + " is not available for subscription");
        }
        Subscription sub = new Subscription();
        sub.setCustomer(customer);
        sub.setProduct(product);
        sub.setQuantity(req.quantity());
        sub.setFrequency(req.frequency());
        sub.setDeliverySlot(req.deliverySlot());
        sub.setNextDeliveryDate(req.startDate() != null ? req.startDate() : LocalDate.now(ZONE).plusDays(1));
        sub.setDeliveryAddress(toEntity(req.deliveryAddress()));
        return subscriptions.save(sub);
    }

    @Transactional
    public Subscription changeStatus(UUID id, UUID customerId, Subscription.Status status) {
        Subscription sub = subscriptions.findById(id)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Subscription not found"));
        if (!sub.getCustomer().getId().equals(customerId)) {
            throw new ResponseStatusException(FORBIDDEN, "Not your subscription");
        }
        sub.setStatus(status);
        return sub;
    }

    @Transactional(readOnly = true)
    public List<Subscription> listForCustomer(UUID customerId) {
        return subscriptions.findByCustomerIdOrderByCreatedAtDesc(customerId);
    }

    /**
     * Runs every day at 21:00 IST: for each active subscription due on/before today,
     * generate an order and advance the schedule.
     * Each subscription is processed in its OWN transaction (via the self proxy) so a
     * single failure only skips that subscription instead of rolling back the whole run.
     */
    @Scheduled(cron = "0 0 21 * * *", zone = "Asia/Kolkata")
    public void generateDueOrders() {
        LocalDate today = LocalDate.now(ZONE);
        List<UUID> dueIds = subscriptions
                .findByStatusAndNextDeliveryDateLessThanEqual(Subscription.Status.ACTIVE, today)
                .stream().map(Subscription::getId).toList();
        log.info("Subscription generator: {} due subscription(s) for {}", dueIds.size(), today);
        for (UUID id : dueIds) {
            try {
                self.processDueSubscription(id);
            } catch (Exception e) {
                log.error("Failed to generate order for subscription {}", id, e);
            }
        }
    }

    /** Generates one order and advances the schedule in an isolated transaction. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void processDueSubscription(UUID subscriptionId) {
        Subscription sub = subscriptions.findById(subscriptionId).orElse(null);
        if (sub == null || sub.getStatus() != Subscription.Status.ACTIVE) return;
        orderService.placeOrder(sub.getCustomer(), toOrderRequest(sub));
        sub.setNextDeliveryDate(sub.advanceFrom(sub.getNextDeliveryDate()));
    }

    private PlaceOrderRequest toOrderRequest(Subscription sub) {
        DeliveryAddress a = sub.getDeliveryAddress();
        AddressRequest addr = new AddressRequest(a.getLine1(), a.getLine2(), a.getCity(),
                a.getPincode(), a.getLandmark(), a.getLatitude(), a.getLongitude());
        return new PlaceOrderRequest(
                List.of(new LineItemRequest(sub.getProduct().getId(), sub.getQuantity())),
                addr, PaymentMethod.COD, sub.getDeliverySlot(), null);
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
}
