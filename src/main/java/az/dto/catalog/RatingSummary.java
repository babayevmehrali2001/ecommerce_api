package ecommerce_api.dto.catalog;

import java.math.BigDecimal;

public record RatingSummary(BigDecimal average, long count) {}
