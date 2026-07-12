package com.ksheera.promotion;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;

@Service
public class PromotionService {

    private final PromoCodeRepository repo;

    public PromotionService(PromoCodeRepository repo) {
        this.repo = repo;
    }

    public record Discount(String code, BigDecimal amount) {}

    /**
     * Validates a promo code against the given subtotal and returns the discount.
     * @throws IllegalArgumentException if the code is invalid/expired/ineligible.
     */
    public Discount evaluate(String code, BigDecimal subtotal) {
        PromoCode promo = repo.findByCodeIgnoreCase(code.trim())
                .orElseThrow(() -> new IllegalArgumentException("Invalid promo code"));

        Instant now = Instant.now();
        if (!promo.isActive()) throw new IllegalArgumentException("Promo code is not active");
        if (promo.getValidFrom() != null && now.isBefore(promo.getValidFrom()))
            throw new IllegalArgumentException("Promo code is not yet valid");
        if (promo.getValidUntil() != null && now.isAfter(promo.getValidUntil()))
            throw new IllegalArgumentException("Promo code has expired");
        if (promo.getUsageLimit() != null && promo.getTimesUsed() >= promo.getUsageLimit())
            throw new IllegalArgumentException("Promo code usage limit reached");
        if (subtotal.compareTo(promo.getMinOrderAmount()) < 0)
            throw new IllegalArgumentException("Order does not meet the minimum for this promo (₹"
                    + promo.getMinOrderAmount() + ")");

        BigDecimal discount;
        if (promo.getType() == PromoCode.Type.PERCENT) {
            discount = subtotal.multiply(promo.getValue()).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            if (promo.getMaxDiscount() != null && discount.compareTo(promo.getMaxDiscount()) > 0) {
                discount = promo.getMaxDiscount();
            }
        } else {
            discount = promo.getValue();
        }
        // Never discount more than the subtotal.
        if (discount.compareTo(subtotal) > 0) discount = subtotal;
        return new Discount(promo.getCode(), discount);
    }

    @Transactional
    public void recordRedemption(String code) {
        // Atomic conditional increment — no lost updates, never exceeds usageLimit.
        repo.incrementUsage(code);
    }
}
