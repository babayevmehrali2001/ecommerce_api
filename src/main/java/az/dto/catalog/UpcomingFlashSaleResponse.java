package ecommerce_api.dto.catalog;

import java.time.LocalDateTime;

public record UpcomingFlashSaleResponse(
        Long id,
        String name,
        LocalDateTime startsAt,
        LocalDateTime endsAt,
        long itemCount
) {}
