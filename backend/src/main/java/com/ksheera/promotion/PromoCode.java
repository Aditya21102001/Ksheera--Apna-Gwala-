package com.ksheera.promotion;

import com.ksheera.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "promo_codes")
@Getter
@Setter
@NoArgsConstructor
public class PromoCode extends BaseEntity {

    public enum Type { PERCENT, FLAT }

    @Column(nullable = false, unique = true)
    private String code;

    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Type type = Type.PERCENT;

    /** Percent (0–100) or flat ₹ amount depending on {@link #type}. */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal value;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal minOrderAmount = BigDecimal.ZERO;

    /** Cap on the discount for PERCENT codes; null = uncapped. */
    @Column(precision = 10, scale = 2)
    private BigDecimal maxDiscount;

    private Instant validFrom;
    private Instant validUntil;

    /** Total redemptions allowed; null = unlimited. */
    private Integer usageLimit;

    @Column(nullable = false)
    private int timesUsed = 0;

    @Column(nullable = false)
    private boolean active = true;

    /** Whether to broadcast this promo as a push/WhatsApp campaign. */
    @Column(nullable = false)
    private boolean broadcast = false;
}
