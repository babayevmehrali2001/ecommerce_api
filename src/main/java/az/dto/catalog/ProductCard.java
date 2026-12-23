package ecommerce_api.dto.catalog;

import java.math.BigDecimal;
import java.util.List;

public record ProductCard(
        Long id,
        String name,
        String brandName,
        String brandSlug,
        String categorySlug,
        BigDecimal price,
        BigDecimal originalPrice,
        String imageUrl,
        List<String> colors,
        List<String> sizes,
        BigDecimal rating,
        long reviewCount,
        List<String> tags
) {}
