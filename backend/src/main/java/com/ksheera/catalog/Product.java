package com.ksheera.catalog;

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

@Entity
@Table(name = "products")
@Getter
@Setter
@NoArgsConstructor
public class Product extends BaseEntity {

    @Column(nullable = false)
    private String name;

    @Column(length = 2000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ProductCategory category = ProductCategory.OTHER;

    /** Price per unit, in the smallest sensible major unit (₹). */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    /** e.g. "500 ml", "1 kg", "250 g" */
    @Column(nullable = false)
    private String unitLabel;

    private String imageUrl;

    /** Available stock; null means made-to-order / unlimited. */
    private Integer stockQuantity;

    /** Can this product be subscribed to (recurring delivery)? */
    @Column(nullable = false)
    private boolean subscribable = false;

    @Column(nullable = false)
    private boolean active = true;

    /** Highlight on storefront (best-seller / farm-special). */
    @Column(nullable = false)
    private boolean featured = false;
}
