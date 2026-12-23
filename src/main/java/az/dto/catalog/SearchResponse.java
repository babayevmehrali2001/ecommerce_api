package ecommerce_api.dto.catalog;

import java.util.List;

public record SearchResponse(String query, String didYouMean, List<ProductCard> items) {}
