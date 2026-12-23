package ecommerce_api.dto.catalog;

import java.math.BigDecimal;

public record VariantResponse(
        Long id,
        String color,
        String size,
        String sku,
        BigDecimal price,
        BigDecimal originalPrice,
        Integer stockQuantity,
        Boolean inStock
) {}
