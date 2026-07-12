package com.ksheera.catalog;

import com.ksheera.catalog.dto.ProductDto;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

import static org.springframework.http.HttpStatus.NOT_FOUND;

@RestController
@RequestMapping("/catalog")
public class CatalogController {

    private final ProductRepository products;

    public CatalogController(ProductRepository products) {
        this.products = products;
    }

    @GetMapping("/products")
    public List<ProductDto> list(@RequestParam(required = false) ProductCategory category,
                                 @RequestParam(required = false) String q) {
        List<Product> result;
        if (StringUtils.hasText(q)) {
            result = products.search(q);
        } else if (category != null) {
            result = products.findByCategoryAndActiveTrue(category);
        } else {
            result = products.findByActiveTrueOrderByFeaturedDescNameAsc();
        }
        return result.stream().map(ProductDto::from).toList();
    }

    @GetMapping("/products/{id}")
    public ProductDto get(@PathVariable UUID id) {
        return products.findById(id)
                .filter(Product::isActive)
                .map(ProductDto::from)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Product not found"));
    }
}
