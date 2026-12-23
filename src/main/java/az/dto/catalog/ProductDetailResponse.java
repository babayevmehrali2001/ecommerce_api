package ecommerce_api.dto.catalog;

import java.math.BigDecimal;
import java.util.List;

public record ProductDetailResponse(
        Long id,
        String name,
        String description,
        BigDecimal basePrice,
        BrandInfo brand,
        CategoryResponse category,
        List<ProductImageResponse> images,
        List<VariantResponse> variants,
        List<String> colors,
        List<String> sizes,
        RatingSummary rating,
        List<String> tags,
        List<ProductCard> related
) {}
