package com.ksheera.admin;

import com.ksheera.catalog.Product;
import com.ksheera.catalog.ProductRepository;
import com.ksheera.catalog.dto.ProductDto;
import com.ksheera.catalog.dto.ProductRequest;
import jakarta.validation.Valid;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

import static org.springframework.http.HttpStatus.NOT_FOUND;

@RestController
@RequestMapping("/admin/products")
public class AdminProductController {

    private final ProductRepository products;

    public AdminProductController(ProductRepository products) {
        this.products = products;
    }

    @GetMapping
    public List<ProductDto> list() {
        return products.findAll().stream().map(ProductDto::from).toList();
    }

    @PostMapping
    public ProductDto create(@Valid @RequestBody ProductRequest req) {
        return ProductDto.from(products.save(apply(new Product(), req)));
    }

    @PutMapping("/{id}")
    @Transactional
    public ProductDto update(@PathVariable UUID id, @Valid @RequestBody ProductRequest req) {
        Product product = products.findById(id)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Product not found"));
        return ProductDto.from(apply(product, req));
    }

    @DeleteMapping("/{id}")
    @Transactional
    public void deactivate(@PathVariable UUID id) {
        products.findById(id).ifPresent(p -> p.setActive(false));
    }

    private Product apply(Product p, ProductRequest r) {
        p.setName(r.name());
        p.setDescription(r.description());
        p.setCategory(r.category());
        p.setPrice(r.price());
        p.setUnitLabel(r.unitLabel());
        p.setImageUrl(r.imageUrl());
        p.setStockQuantity(r.stockQuantity());
        p.setSubscribable(r.subscribable());
        p.setFeatured(r.featured());
        if (r.active() != null) p.setActive(r.active());
        return p;
    }
}
