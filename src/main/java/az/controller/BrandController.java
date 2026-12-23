package ecommerce_api.controller;

import ecommerce_api.dto.ApiResponse;
import ecommerce_api.dto.Paged;
import ecommerce_api.dto.catalog.BrandStoreResponse;
import ecommerce_api.service.ProductService;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@Tag(name = "Brands")
@RestController
@RequestMapping("/api/brands")
@RequiredArgsConstructor
public class BrandController {

    private final ProductService productService;

    @GetMapping("/{slug}")
    public ApiResponse<BrandStoreResponse> getBrandStore(
            @PathVariable String slug,
            @Parameter(schema = @Schema(allowableValues = {"relevance", "price_asc", "price_desc", "newest"}))
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer limit,
            @RequestParam(required = false) String size,
            @RequestParam(required = false) String color,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice) {

        Paged<BrandStoreResponse> result = productService.getBrandStore(
                slug, sort, page, limit, size, color, minPrice, maxPrice);
        return new ApiResponse<>(true, "OK", result.data(), result.pagination());
    }
}
