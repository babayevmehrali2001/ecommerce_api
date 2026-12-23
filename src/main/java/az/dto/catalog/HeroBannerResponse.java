package ecommerce_api.dto.catalog;

public record HeroBannerResponse(
        Long id,
        String title,
        String subtitle,
        String imageUrl,
        String ctaText,
        String ctaLink,
        Integer displayOrder
) {}
