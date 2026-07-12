package com.ksheera.payment.dto;

import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;

public final class PaymentDtos {

    private PaymentDtos() {}

    /** Returned to the frontend to open the Razorpay checkout widget. */
    public record CheckoutSession(
            String razorpayOrderId,
            String razorpayKeyId,
            long amountPaise,
            String currency,
            String orderNumber,
            String customerName,
            String customerEmail,
            String customerPhone
    ) {}

    /** Sent by the frontend after the Razorpay widget succeeds. */
    public record VerifyRequest(
            @NotBlank String razorpayOrderId,
            @NotBlank String razorpayPaymentId,
            @NotBlank String razorpaySignature
    ) {}

    public record PaymentResult(String orderId, String status, BigDecimal amount) {}
}
