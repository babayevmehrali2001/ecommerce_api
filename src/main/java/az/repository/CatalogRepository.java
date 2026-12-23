package ecommerce_api.repository;

import ecommerce_api.dto.catalog.*;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class CatalogRepository {

    private static final String CARD_SELECT = """
            SELECT p.id, p.name, p.created_at,
                   b.name AS brand_name, b.slug AS brand_slug, c.slug AS category_slug,
                   (SELECT MIN(v.price) FROM product_variants v
                     WHERE v.product_id = p.id AND v.is_active = TRUE) AS min_price,
                   (SELECT MAX(v.original_price) FROM product_variants v
                     WHERE v.product_id = p.id AND v.is_active = TRUE) AS original_price,
                   (SELECT GROUP_CONCAT(DISTINCT v.color ORDER BY v.color SEPARATOR ',') FROM product_variants v
                     WHERE v.product_id = p.id AND v.is_active = TRUE) AS colors,
                   (SELECT GROUP_CONCAT(DISTINCT v.size ORDER BY v.size SEPARATOR ',') FROM product_variants v
                     WHERE v.product_id = p.id AND v.is_active = TRUE) AS sizes,
                   (SELECT i.image_url FROM product_images i
                     WHERE i.product_id = p.id ORDER BY i.is_primary DESC, i.display_order LIMIT 1) AS image_url,
                   (SELECT ROUND(AVG(r.rating), 1) FROM reviews r WHERE r.product_id = p.id) AS rating,
                   (SELECT COUNT(*) FROM reviews r WHERE r.product_id = p.id) AS review_count,
                   (SELECT GROUP_CONCAT(t.tag_type SEPARATOR ',') FROM product_tags t
                     WHERE t.product_id = p.id) AS tags
            """;

    private static final String PRODUCT_FROM = """
            FROM products p
            JOIN brands b ON b.id = p.brand_id
            JOIN categories c ON c.id = p.category_id
            LEFT JOIN categories pc ON pc.id = c.parent_category_id
            """;

    private final NamedParameterJdbcTemplate jdbc;

    public List<ProductCard> findProductCards(ProductFilter filter) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        String where = buildWhere(filter, params);

        params.addValue("limit", filter.getLimit());
        params.addValue("offset", (filter.getPage() - 1) * filter.getLimit());

        String sql = CARD_SELECT + PRODUCT_FROM + where
                + " ORDER BY " + orderBy(filter.getSort())
                + " LIMIT :limit OFFSET :offset";

        return jdbc.query(sql, params, (rs, rowNum) -> mapCard(rs));
    }

    public long countProducts(ProductFilter filter) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        String sql = "SELECT COUNT(*) " + PRODUCT_FROM + buildWhere(filter, params);
        Long count = jdbc.queryForObject(sql, params, Long.class);
        return count == null ? 0 : count;
    }

    private String buildWhere(ProductFilter filter, MapSqlParameterSource params) {
        StringBuilder where = new StringBuilder(" WHERE p.is_active = TRUE");

        if (filter.getCategory() != null) {
            where.append(" AND (c.slug = :category OR pc.slug = :category)");
            params.addValue("category", filter.getCategory());
        }
        if (filter.getCategoryId() != null) {
            where.append(" AND p.category_id = :categoryId");
            params.addValue("categoryId", filter.getCategoryId());
        }
        if (filter.getExcludeId() != null) {
            where.append(" AND p.id <> :excludeId");
            params.addValue("excludeId", filter.getExcludeId());
        }
        if (filter.getBrandSlug() != null) {
            where.append(" AND b.slug = :brandSlug");
            params.addValue("brandSlug", filter.getBrandSlug());
        }
        if (filter.getQuery() != null) {
            where.append(" AND (p.name LIKE :query OR b.name LIKE :query)");
            params.addValue("query", "%" + filter.getQuery() + "%");
        }
        if (filter.getTag() != null) {
            where.append(" AND EXISTS (SELECT 1 FROM product_tags t WHERE t.product_id = p.id AND t.tag_type = :tag)");
            params.addValue("tag", filter.getTag());
        }

        StringBuilder variant = new StringBuilder();
        if (!filter.getSizes().isEmpty()) {
            variant.append(" AND v.size IN (:sizes)");
            params.addValue("sizes", filter.getSizes());
        }
        if (!filter.getColors().isEmpty()) {
            variant.append(" AND v.color IN (:colors)");
            params.addValue("colors", filter.getColors());
        }
        if (filter.getMinPrice() != null) {
            variant.append(" AND v.price >= :minPrice");
            params.addValue("minPrice", filter.getMinPrice());
        }
        if (filter.getMaxPrice() != null) {
            variant.append(" AND v.price <= :maxPrice");
            params.addValue("maxPrice", filter.getMaxPrice());
        }
        if (!variant.isEmpty()) {
            where.append(" AND EXISTS (SELECT 1 FROM product_variants v WHERE v.product_id = p.id AND v.is_active = TRUE")
                    .append(variant)
                    .append(")");
        }

        return where.toString();
    }

    private String orderBy(String sort) {
        return switch (sort) {
            case "price_asc" -> "min_price ASC, p.id ASC";
            case "price_desc" -> "min_price DESC, p.id ASC";
            case "newest" -> "p.created_at DESC, p.id DESC";
            default -> "(SELECT COUNT(*) FROM product_tags t WHERE t.product_id = p.id AND t.tag_type = 'best_seller') DESC, p.id ASC";
        };
    }

    private ProductCard mapCard(ResultSet rs) throws SQLException {
        return new ProductCard(
                rs.getLong("id"),
                rs.getString("name"),
                rs.getString("brand_name"),
                rs.getString("brand_slug"),
                rs.getString("category_slug"),
                rs.getBigDecimal("min_price"),
                rs.getBigDecimal("original_price"),
                rs.getString("image_url"),
                split(rs.getString("colors")),
                split(rs.getString("sizes")),
                rs.getBigDecimal("rating"),
                rs.getLong("review_count"),
                split(rs.getString("tags"))
        );
    }

    public List<HeroBannerResponse> findActiveHeroBanners() {
        String sql = """
                SELECT id, title, subtitle, image_url, cta_text, cta_link, display_order
                FROM hero_banners
                WHERE is_active = TRUE
                ORDER BY display_order, id
                """;
        return jdbc.query(sql, (rs, rowNum) -> new HeroBannerResponse(
                rs.getLong("id"),
                rs.getString("title"),
                rs.getString("subtitle"),
                rs.getString("image_url"),
                rs.getString("cta_text"),
                rs.getString("cta_link"),
                rs.getInt("display_order")
        ));
    }

    public List<CategoryResponse> findMainCategories() {
        String sql = """
                SELECT id, name, slug, icon_url
                FROM categories
                WHERE parent_category_id IS NULL
                ORDER BY id
                """;
        return jdbc.query(sql, (rs, rowNum) -> new CategoryResponse(
                rs.getLong("id"),
                rs.getString("name"),
                rs.getString("slug"),
                rs.getString("icon_url")
        ));
    }

    public Optional<ProductBase> findProductBase(Long id) {
        String sql = """
                SELECT p.id, p.name, p.description, p.base_price, p.category_id,
                       b.id AS brand_id, b.name AS brand_name, b.slug AS brand_slug,
                       b.logo_url AS brand_logo_url, b.description AS brand_description,
                       c.name AS category_name, c.slug AS category_slug, c.icon_url AS category_icon_url
                FROM products p
                JOIN brands b ON b.id = p.brand_id
                JOIN categories c ON c.id = p.category_id
                WHERE p.id = :id AND p.is_active = TRUE
                """;
        List<ProductBase> list = jdbc.query(sql, new MapSqlParameterSource("id", id), (rs, rowNum) -> new ProductBase(
                rs.getLong("id"),
                rs.getString("name"),
                rs.getString("description"),
                rs.getBigDecimal("base_price"),
                new BrandInfo(
                        rs.getLong("brand_id"),
                        rs.getString("brand_name"),
                        rs.getString("brand_slug"),
                        rs.getString("brand_logo_url"),
                        rs.getString("brand_description")),
                new CategoryResponse(
                        rs.getLong("category_id"),
                        rs.getString("category_name"),
                        rs.getString("category_slug"),
                        rs.getString("category_icon_url"))
        ));
        return list.stream().findFirst();
    }

    public List<ProductImageResponse> findImages(Long productId) {
        String sql = """
                SELECT image_url, display_order, is_primary
                FROM product_images
                WHERE product_id = :id
                ORDER BY is_primary DESC, display_order
                """;
        return jdbc.query(sql, new MapSqlParameterSource("id", productId), (rs, rowNum) -> new ProductImageResponse(
                rs.getString("image_url"),
                rs.getInt("display_order"),
                rs.getBoolean("is_primary")
        ));
    }

    public List<VariantResponse> findVariants(Long productId) {
        String sql = """
                SELECT id, color, size, sku, price, original_price, stock_quantity
                FROM product_variants
                WHERE product_id = :id AND is_active = TRUE
                ORDER BY color, size
                """;
        return jdbc.query(sql, new MapSqlParameterSource("id", productId), (rs, rowNum) -> new VariantResponse(
                rs.getLong("id"),
                rs.getString("color"),
                rs.getString("size"),
                rs.getString("sku"),
                rs.getBigDecimal("price"),
                rs.getBigDecimal("original_price"),
                rs.getInt("stock_quantity"),
                rs.getInt("stock_quantity") > 0
        ));
    }

    public RatingSummary findRating(Long productId) {
        String sql = """
                SELECT ROUND(AVG(rating), 1) AS average, COUNT(*) AS cnt
                FROM reviews
                WHERE product_id = :id
                """;
        return jdbc.queryForObject(sql, new MapSqlParameterSource("id", productId), (rs, rowNum) ->
                new RatingSummary(rs.getBigDecimal("average"), rs.getLong("cnt")));
    }

    public List<String> findTags(Long productId) {
        String sql = "SELECT tag_type FROM product_tags WHERE product_id = :id ORDER BY tag_type";
        return jdbc.queryForList(sql, new MapSqlParameterSource("id", productId), String.class);
    }

    public Optional<BrandInfo> findBrandBySlug(String slug) {
        String sql = "SELECT id, name, slug, logo_url, description FROM brands WHERE slug = :slug";
        List<BrandInfo> list = jdbc.query(sql, new MapSqlParameterSource("slug", slug), (rs, rowNum) -> new BrandInfo(
                rs.getLong("id"),
                rs.getString("name"),
                rs.getString("slug"),
                rs.getString("logo_url"),
                rs.getString("description")
        ));
        return list.stream().findFirst();
    }

    public List<String> findSearchDictionary() {
        String sql = """
                SELECT name FROM products WHERE is_active = TRUE
                UNION SELECT name FROM brands
                UNION SELECT name FROM categories
                """;
        return jdbc.queryForList(sql, new MapSqlParameterSource(), String.class);
    }

    public Optional<FlashSaleRow> findActiveFlashSale() {
        String sql = """
                SELECT id, name, starts_at, ends_at
                FROM flash_sales
                WHERE is_active = TRUE AND NOW() BETWEEN starts_at AND ends_at
                ORDER BY ends_at
                LIMIT 1
                """;
        List<FlashSaleRow> list = jdbc.query(sql, (rs, rowNum) -> mapFlashSale(rs));
        return list.stream().findFirst();
    }

    public List<UpcomingFlashSaleResponse> findUpcomingFlashSales() {
        String sql = """
                SELECT fs.id, fs.name, fs.starts_at, fs.ends_at,
                       (SELECT COUNT(*) FROM flash_sale_items fsi WHERE fsi.flash_sale_id = fs.id) AS item_count
                FROM flash_sales fs
                WHERE fs.is_active = TRUE AND fs.starts_at > NOW()
                ORDER BY fs.starts_at
                """;
        return jdbc.query(sql, (rs, rowNum) -> new UpcomingFlashSaleResponse(
                rs.getLong("id"),
                rs.getString("name"),
                toLocal(rs.getTimestamp("starts_at")),
                toLocal(rs.getTimestamp("ends_at")),
                rs.getLong("item_count")
        ));
    }

    public List<FlashSaleItemResponse> findFlashSaleItems(Long flashSaleId) {
        String sql = """
                SELECT fsi.product_variant_id, p.id AS product_id, p.name AS product_name,
                       v.color, v.size, v.price,
                       fsi.discount_percentage, fsi.sold_count, fsi.stock_limit,
                       (SELECT i.image_url FROM product_images i
                         WHERE i.product_id = p.id ORDER BY i.is_primary DESC, i.display_order LIMIT 1) AS image_url
                FROM flash_sale_items fsi
                JOIN product_variants v ON v.id = fsi.product_variant_id
                JOIN products p ON p.id = v.product_id
                WHERE fsi.flash_sale_id = :id
                ORDER BY fsi.id
                """;
        return jdbc.query(sql, new MapSqlParameterSource("id", flashSaleId), (rs, rowNum) -> {
            BigDecimal price = rs.getBigDecimal("price");
            BigDecimal discount = rs.getBigDecimal("discount_percentage");
            BigDecimal salePrice = price
                    .multiply(BigDecimal.valueOf(100).subtract(discount))
                    .divide(BigDecimal.valueOf(100), 2, java.math.RoundingMode.HALF_UP);
            int sold = rs.getInt("sold_count");
            int limit = rs.getInt("stock_limit");
            int soldPercentage = limit == 0 ? 0 : Math.round(sold * 100f / limit);

            return new FlashSaleItemResponse(
                    rs.getLong("product_variant_id"),
                    rs.getLong("product_id"),
                    rs.getString("product_name"),
                    rs.getString("color"),
                    rs.getString("size"),
                    rs.getString("image_url"),
                    price,
                    salePrice,
                    discount,
                    sold,
                    limit,
                    soldPercentage
            );
        });
    }

    public boolean flashSaleExists(Long id) {
        String sql = "SELECT COUNT(*) FROM flash_sales WHERE id = :id";
        Long count = jdbc.queryForObject(sql, new MapSqlParameterSource("id", id), Long.class);
        return count != null && count > 0;
    }

    public boolean notifyRequestExists(Long flashSaleId, String email) {
        String sql = "SELECT COUNT(*) FROM notify_requests WHERE flash_sale_id = :id AND email = :email";
        Long count = jdbc.queryForObject(sql,
                new MapSqlParameterSource("id", flashSaleId).addValue("email", email), Long.class);
        return count != null && count > 0;
    }

    public void saveNotifyRequest(Long flashSaleId, String email) {
        String sql = "INSERT INTO notify_requests (flash_sale_id, email) VALUES (:id, :email)";
        jdbc.update(sql, new MapSqlParameterSource("id", flashSaleId).addValue("email", email));
    }

    private FlashSaleRow mapFlashSale(ResultSet rs) throws SQLException {
        return new FlashSaleRow(
                rs.getLong("id"),
                rs.getString("name"),
                toLocal(rs.getTimestamp("starts_at")),
                toLocal(rs.getTimestamp("ends_at"))
        );
    }

    private LocalDateTime toLocal(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toLocalDateTime();
    }

    private List<String> split(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        return new ArrayList<>(List.of(value.split(",")));
    }

    public record ProductBase(
            Long id,
            String name,
            String description,
            BigDecimal basePrice,
            BrandInfo brand,
            CategoryResponse category
    ) {}

    public record FlashSaleRow(Long id, String name, LocalDateTime startsAt, LocalDateTime endsAt) {}
}
