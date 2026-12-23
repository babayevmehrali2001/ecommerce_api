package ecommerce_api.dto.catalog;

import java.time.LocalDateTime;
import java.util.List;

public record FlashSaleResponse(
        Long id,
        String name,
        LocalDateTime startsAt,
        LocalDateTime endsAt,
        Long secondsLeft,
        List<FlashSaleItemResponse> items
) {}
