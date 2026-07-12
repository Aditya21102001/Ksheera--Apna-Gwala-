package com.ksheera.payment;

import com.ksheera.config.AppProperties;
import com.ksheera.order.Order;
import com.ksheera.order.OrderRepository;
import com.ksheera.order.OrderService;
import com.ksheera.order.OrderStatus;
import com.ksheera.order.PaymentMethod;
import com.ksheera.payment.dto.PaymentDtos.CheckoutSession;
import com.ksheera.payment.dto.PaymentDtos.PaymentResult;
import com.ksheera.payment.dto.PaymentDtos.VerifyRequest;
import com.ksheera.user.User;
import com.razorpay.RazorpayClient;
import com.razorpay.Utils;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.FORBIDDEN;
import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final RazorpayClient razorpay;
    private final OrderRepository orders;
    private final OrderService orderService;
    private final AppProperties props;

    public PaymentService(RazorpayClient razorpay, OrderRepository orders,
                          OrderService orderService, AppProperties props) {
        this.razorpay = razorpay;
        this.orders = orders;
        this.orderService = orderService;
        this.props = props;
    }

    @Transactional
    public CheckoutSession createCheckoutSession(UUID orderId, User user) {
        Order order = orders.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Order not found"));
        if (!order.getCustomer().getId().equals(user.getId())) {
            throw new ResponseStatusException(FORBIDDEN, "Not your order");
        }
        if (order.getPaymentMethod() != PaymentMethod.RAZORPAY) {
            throw new ResponseStatusException(BAD_REQUEST, "Order is not a Razorpay order");
        }
        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            throw new ResponseStatusException(BAD_REQUEST, "Order is already paid");
        }

        long amountPaise = order.getTotal().movePointRight(2).longValueExact();

        // Reuse the existing Razorpay order on a repeat checkout instead of orphaning it.
        if (order.getRazorpayOrderId() != null) {
            return new CheckoutSession(order.getRazorpayOrderId(), props.razorpay().keyId(), amountPaise,
                    props.razorpay().currency(), order.getOrderNumber(),
                    user.getFullName(), user.getEmail(), user.getPhone());
        }
        try {
            JSONObject request = new JSONObject()
                    .put("amount", amountPaise)
                    .put("currency", props.razorpay().currency())
                    .put("receipt", order.getOrderNumber())
                    .put("notes", new JSONObject().put("orderId", order.getId().toString()));
            com.razorpay.Order rzpOrder = razorpay.orders.create(request);
            String razorpayOrderId = rzpOrder.get("id");
            order.setRazorpayOrderId(razorpayOrderId);

            return new CheckoutSession(
                    razorpayOrderId,
                    props.razorpay().keyId(),
                    amountPaise,
                    props.razorpay().currency(),
                    order.getOrderNumber(),
                    user.getFullName(),
                    user.getEmail(),
                    user.getPhone());
        } catch (Exception e) {
            log.error("Failed to create Razorpay order for {}", order.getOrderNumber(), e);
            throw new ResponseStatusException(BAD_REQUEST, "Could not initiate payment");
        }
    }

    @Transactional
    public PaymentResult verifyAndConfirm(VerifyRequest req, User user) {
        Order order = orders.findByRazorpayOrderId(req.razorpayOrderId())
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Order not found"));
        if (!order.getCustomer().getId().equals(user.getId())) {
            throw new ResponseStatusException(FORBIDDEN, "Not your order");
        }

        boolean valid;
        try {
            JSONObject options = new JSONObject()
                    .put("razorpay_order_id", req.razorpayOrderId())
                    .put("razorpay_payment_id", req.razorpayPaymentId())
                    .put("razorpay_signature", req.razorpaySignature());
            valid = Utils.verifyPaymentSignature(options, props.razorpay().keySecret());
        } catch (Exception e) {
            throw new ResponseStatusException(BAD_REQUEST, "Signature verification failed");
        }
        if (!valid) {
            throw new ResponseStatusException(BAD_REQUEST, "Invalid payment signature");
        }

        markPaid(order, req.razorpayPaymentId());
        return new PaymentResult(order.getId().toString(), order.getPaymentStatus().name(), order.getTotal());
    }

    /** Idempotent webhook handler for Razorpay events (payment.captured / payment.failed). */
    @Transactional
    public void handleWebhook(String payload, String signature) {
        boolean valid;
        try {
            valid = Utils.verifyWebhookSignature(payload, signature, props.razorpay().webhookSecret());
        } catch (Exception e) {
            throw new ResponseStatusException(BAD_REQUEST, "Invalid webhook signature");
        }
        if (!valid) throw new ResponseStatusException(BAD_REQUEST, "Invalid webhook signature");

        JSONObject event = new JSONObject(payload);
        String type = event.optString("event");
        JSONObject entity = event.optJSONObject("payload") != null
                ? event.getJSONObject("payload").optJSONObject("payment") : null;
        JSONObject payment = entity != null ? entity.optJSONObject("entity") : null;
        if (payment == null) {
            log.warn("Webhook {} without payment entity, ignoring", type);
            return;
        }
        String razorpayOrderId = payment.optString("order_id");
        String paymentId = payment.optString("id");
        long capturedPaise = payment.optLong("amount", -1);

        orders.findByRazorpayOrderId(razorpayOrderId).ifPresent(order -> {
            if ("payment.captured".equals(type)) {
                if (!amountMatches(order, capturedPaise)) {
                    log.warn("Webhook amount mismatch for {}: captured {} paise, expected {}",
                            order.getOrderNumber(), capturedPaise, order.getTotal());
                    return;
                }
                markPaid(order, paymentId);
            } else if ("payment.failed".equals(type)) {
                // Never override a genuinely paid/refunded order — a late/duplicate
                // failed event for an earlier declined attempt must not undo capture.
                if (order.getPaymentStatus() == PaymentStatus.PENDING) {
                    order.setPaymentStatus(PaymentStatus.FAILED);
                }
            }
        });
    }

    private boolean amountMatches(Order order, long capturedPaise) {
        if (capturedPaise < 0) return true; // amount absent in payload — don't block
        long expected = order.getTotal().movePointRight(2).longValueExact();
        return capturedPaise == expected;
    }

    private void markPaid(Order order, String paymentId) {
        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            return; // idempotent — already confirmed via verify or a prior webhook
        }
        order.setRazorpayPaymentId(paymentId);
        order.setPaymentStatus(PaymentStatus.PAID);
        if (order.getStatus() == OrderStatus.PLACED) {
            orderService.transition(order.getId(), OrderStatus.CONFIRMED, "Payment received");
        }
    }
}
