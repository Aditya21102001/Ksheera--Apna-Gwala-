package com.ksheera.payment;

import com.ksheera.payment.dto.PaymentDtos.CheckoutSession;
import com.ksheera.payment.dto.PaymentDtos.PaymentResult;
import com.ksheera.payment.dto.PaymentDtos.VerifyRequest;
import com.ksheera.user.User;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    /** Create a Razorpay order and return the details needed to open the checkout widget. */
    @PostMapping("/razorpay/order/{orderId}")
    public CheckoutSession createSession(@AuthenticationPrincipal User user, @PathVariable UUID orderId) {
        return paymentService.createCheckoutSession(orderId, user);
    }

    /** Verify the payment signature returned by the Razorpay widget. */
    @PostMapping("/razorpay/verify")
    public PaymentResult verify(@AuthenticationPrincipal User user, @Valid @RequestBody VerifyRequest req) {
        return paymentService.verifyAndConfirm(req, user);
    }

    /** Razorpay server-to-server webhook (public; authenticated by HMAC signature). */
    @PostMapping("/webhook")
    public ResponseEntity<Void> webhook(@RequestBody String payload,
                                        @RequestHeader("X-Razorpay-Signature") String signature) {
        paymentService.handleWebhook(payload, signature);
        return ResponseEntity.ok().build();
    }
}
