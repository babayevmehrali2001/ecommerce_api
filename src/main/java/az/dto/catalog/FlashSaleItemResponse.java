package ecommerce_api.dto.catalog;

import java.math.BigDecimal;

public record FlashSaleItemResponse(
        Long variantId,
        Long productId,
        String productName,
        String color,
        String size,
        String imageUrl,
        BigDecimal originalPrice,
        BigDecimal salePrice,
        BigDecimal discountPercentage,
        Integer soldCount,
        Integer stockLimit,
        Integer soldPercentage
) {}
