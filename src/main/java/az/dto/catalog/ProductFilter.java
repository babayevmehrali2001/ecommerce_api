package ecommerce_api.dto.catalog;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class ProductFilter {
    private String category;
    private Long categoryId;
    private Long excludeId;
    private String brandSlug;
    private String query;
    private String tag;
    private List<String> sizes = List.of();
    private List<String> colors = List.of();
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private String sort = "relevance";
    private int page = 1;
    private int limit = 20;
}
