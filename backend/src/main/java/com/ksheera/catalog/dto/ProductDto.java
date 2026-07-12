package com.ksheera.catalog.dto;

import com.ksheera.catalog.Product;
import com.ksheera.catalog.ProductCategory;

import java.math.BigDecimal;
import java.util.UUID;

public record ProductDto(
        UUID id,
        String name,
        String description,
        ProductCategory category,
        BigDecimal price,
        String unitLabel,
        String imageUrl,
        Integer stockQuantity,
        boolean subscribable,
        boolean featured
) {
    public static ProductDto from(Product p) {
        return new ProductDto(p.getId(), p.getName(), p.getDescription(), p.getCategory(),
                p.getPrice(), p.getUnitLabel(), p.getImageUrl(), p.getStockQuantity(),
                p.isSubscribable(), p.isFeatured());
    }
}
