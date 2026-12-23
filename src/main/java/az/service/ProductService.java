package ecommerce_api.service;

import ecommerce_api.dto.PageResult;
import ecommerce_api.dto.Paged;
import ecommerce_api.dto.Pagination;
import ecommerce_api.dto.catalog.*;
import ecommerce_api.exception.ApiException;
import ecommerce_api.repository.CatalogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ProductService {

    private static final List<String> ALLOWED_SORTS = List.of("relevance", "price_asc", "price_desc", "newest");
    private static final int DEFAULT_LIMIT = 20;
    private static final int MAX_LIMIT = 50;
    private static final int RELATED_LIMIT = 4;
    private static final int BESTSELLERS_LIMIT = 4;
    private static final int MIN_SUGGESTION_LENGTH = 3;

    private final CatalogRepository catalogRepository;

    @Transactional(readOnly = true)
    public PageResult<ProductCard> getProducts(String category, String sort, Integer page, Integer limit,
                                               String size, String color,
                                               BigDecimal minPrice, BigDecimal maxPrice) {
        ProductFilter filter = buildFilter(sort, page, limit, size, color, minPrice, maxPrice);
        filter.setCategory(blankToNull(category));
        return findPage(filter);
    }

    @Transactional(readOnly = true)
    public ProductDetailResponse getProductDetail(Long id) {
        CatalogRepository.ProductBase product = catalogRepository.findProductBase(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Product not found"));

        List<VariantResponse> variants = catalogRepository.findVariants(id);

        List<String> colors = variants.stream().map(VariantResponse::color).distinct().toList();
        List<String> sizes = variants.stream().map(VariantResponse::size).distinct().toList();

        ProductFilter relatedFilter = new ProductFilter();
        relatedFilter.setCategoryId(product.category().id());
        relatedFilter.setExcludeId(id);
        relatedFilter.setLimit(RELATED_LIMIT);

        return new ProductDetailResponse(
                product.id(),
                product.name(),
                product.description(),
                product.basePrice(),
                product.brand(),
                product.category(),
                catalogRepository.findImages(id),
                variants,
                colors,
                sizes,
                catalogRepository.findRating(id),
                catalogRepository.findTags(id),
                catalogRepository.findProductCards(relatedFilter)
        );
    }

    @Transactional(readOnly = true)
    public Paged<SearchResponse> search(String q, Integer page, Integer limit) {
        String query = q == null ? "" : q.trim();
        if (query.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Search query is required");
        }

        ProductFilter filter = buildFilter(null, page, limit, null, null, null, null);
        filter.setQuery(query);

        PageResult<ProductCard> result = findPage(filter);
        String suggestion = result.pagination().total() == 0 ? suggest(query) : null;

        return new Paged<>(new SearchResponse(query, suggestion, result.items()), result.pagination());
    }

    @Transactional(readOnly = true)
    public Paged<BrandStoreResponse> getBrandStore(String slug, String sort, Integer page, Integer limit,
                                                        String size, String color,
                                                        BigDecimal minPrice, BigDecimal maxPrice) {
        BrandInfo brand = catalogRepository.findBrandBySlug(slug)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Brand not found"));

        ProductFilter bestsellerFilter = new ProductFilter();
        bestsellerFilter.setBrandSlug(slug);
        bestsellerFilter.setTag("best_seller");
        bestsellerFilter.setLimit(BESTSELLERS_LIMIT);
        List<ProductCard> bestsellers = catalogRepository.findProductCards(bestsellerFilter);

        ProductFilter filter = buildFilter(sort, page, limit, size, color, minPrice, maxPrice);
        filter.setBrandSlug(slug);
        PageResult<ProductCard> products = findPage(filter);

        return new Paged<>(new BrandStoreResponse(brand, bestsellers, products.items()), products.pagination());
    }

    private PageResult<ProductCard> findPage(ProductFilter filter) {
        List<ProductCard> items = catalogRepository.findProductCards(filter);
        long total = catalogRepository.countProducts(filter);
        return new PageResult<>(items, Pagination.of(filter.getPage(), filter.getLimit(), total));
    }

    private ProductFilter buildFilter(String sort, Integer page, Integer limit,
                                      String size, String color,
                                      BigDecimal minPrice, BigDecimal maxPrice) {
        String finalSort = sort == null || sort.isBlank() ? "relevance" : sort.trim();
        if (!ALLOWED_SORTS.contains(finalSort)) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Invalid sort. Allowed values: " + String.join(", ", ALLOWED_SORTS));
        }

        int finalPage = page == null ? 1 : page;
        if (finalPage < 1) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Page must be at least 1");
        }

        int finalLimit = limit == null ? DEFAULT_LIMIT : limit;
        if (finalLimit < 1 || finalLimit > MAX_LIMIT) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Limit must be between 1 and " + MAX_LIMIT);
        }

        if (minPrice != null && minPrice.signum() < 0 || maxPrice != null && maxPrice.signum() < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Price cannot be negative");
        }
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "minPrice cannot be greater than maxPrice");
        }

        ProductFilter filter = new ProductFilter();
        filter.setSort(finalSort);
        filter.setPage(finalPage);
        filter.setLimit(finalLimit);
        filter.setSizes(splitParam(size));
        filter.setColors(splitParam(color));
        filter.setMinPrice(minPrice);
        filter.setMaxPrice(maxPrice);
        return filter;
    }

    private List<String> splitParam(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        return Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String suggest(String query) {
        String target = query.toLowerCase(Locale.ROOT);

        Set<String> candidates = new LinkedHashSet<>();
        for (String name : catalogRepository.findSearchDictionary()) {
            String lower = name.toLowerCase(Locale.ROOT);
            candidates.add(lower);
            for (String word : lower.split("[^\\p{L}\\p{N}]+")) {
                if (word.length() >= MIN_SUGGESTION_LENGTH) {
                    candidates.add(word);
                }
            }
        }

        int maxDistance = Math.max(1, target.length() / 3);

        return candidates.stream()
                .filter(candidate -> !candidate.equals(target))
                .map(candidate -> new Candidate(candidate, levenshtein(target, candidate)))
                .filter(candidate -> candidate.distance() <= maxDistance)
                .min(Comparator.comparingInt(Candidate::distance))
                .map(Candidate::word)
                .orElse(null);
    }

    private int levenshtein(String a, String b) {
        int[] previous = new int[b.length() + 1];
        int[] current = new int[b.length() + 1];

        for (int j = 0; j <= b.length(); j++) {
            previous[j] = j;
        }

        for (int i = 1; i <= a.length(); i++) {
            current[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                current[j] = Math.min(
                        Math.min(current[j - 1] + 1, previous[j] + 1),
                        previous[j - 1] + cost);
            }
            int[] temp = previous;
            previous = current;
            current = temp;
        }

        return previous[b.length()];
    }

    private record Candidate(String word, int distance) {}
}
