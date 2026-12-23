package ecommerce_api.controller;

import ecommerce_api.dto.ApiResponse;
import ecommerce_api.dto.PageResult;
import ecommerce_api.dto.catalog.ProductCard;
import ecommerce_api.dto.catalog.ProductDetailResponse;
import ecommerce_api.service.ProductService;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@Tag(name = "Products")
@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @GetMapping
    public ApiResponse<List<ProductCard>> getProducts(
            @RequestParam(required = false) String category,
            @Parameter(schema = @Schema(allowableValues = {"relevance", "price_asc", "price_desc", "newest"}))
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer limit,
            @Parameter(description = "Comma separated, e.g. 42,43")
            @RequestParam(required = false) String size,
            @Parameter(description = "Comma separated, e.g. Black,White")
            @RequestParam(required = false) String color,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice) {

        PageResult<ProductCard> result = productService.getProducts(
                category, sort, page, limit, size, color, minPrice, maxPrice);
        return new ApiResponse<>(true, "OK", result.items(), result.pagination());
    }

    @GetMapping("/{id}")
    public ApiResponse<ProductDetailResponse> getProduct(@PathVariable Long id) {
        return new ApiResponse<>(true, "OK", productService.getProductDetail(id));
    }
}
