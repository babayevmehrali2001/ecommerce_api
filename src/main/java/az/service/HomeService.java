package ecommerce_api.service;

import ecommerce_api.dto.catalog.CategoryResponse;
import ecommerce_api.dto.catalog.HeroBannerResponse;
import ecommerce_api.dto.catalog.ProductCard;
import ecommerce_api.dto.catalog.ProductFilter;
import ecommerce_api.repository.CatalogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class HomeService {

    private static final int CURATED_PICKS_LIMIT = 8;

    private final CatalogRepository catalogRepository;

    @Transactional(readOnly = true)
    public List<HeroBannerResponse> getHeroBanners() {
        return catalogRepository.findActiveHeroBanners();
    }

    @Transactional(readOnly = true)
    public List<ProductCard> getCuratedPicks() {
        ProductFilter filter = new ProductFilter();
        filter.setTag("featured");
        filter.setLimit(CURATED_PICKS_LIMIT);
        return catalogRepository.findProductCards(filter);
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> getCategories() {
        return catalogRepository.findMainCategories();
    }
}
