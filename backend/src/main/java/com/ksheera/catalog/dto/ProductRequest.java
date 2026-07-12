package com.ksheera.catalog.dto;

import com.ksheera.catalog.ProductCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record ProductRequest(
        @NotBlank String name,
        String description,
        @NotNull ProductCategory category,
        @NotNull @Positive BigDecimal price,
        @NotBlank String unitLabel,
        String imageUrl,
        Integer stockQuantity,
        boolean subscribable,
        boolean featured,
        Boolean active
) {}
