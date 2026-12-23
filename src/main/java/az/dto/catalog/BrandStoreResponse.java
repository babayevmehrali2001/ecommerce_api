package ecommerce_api.dto.catalog;

import java.util.List;

public record BrandStoreResponse(BrandInfo brand, List<ProductCard> bestsellers, List<ProductCard> products) {}
