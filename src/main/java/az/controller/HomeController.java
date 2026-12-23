package ecommerce_api.controller;

import ecommerce_api.dto.ApiResponse;
import ecommerce_api.dto.catalog.CategoryResponse;
import ecommerce_api.dto.catalog.HeroBannerResponse;
import ecommerce_api.dto.catalog.ProductCard;
import ecommerce_api.service.HomeService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Home")
@RestController
@RequestMapping("/api/home")
@RequiredArgsConstructor
public class HomeController {

    private final HomeService homeService;

    @GetMapping("/hero-banners")
    public ApiResponse<List<HeroBannerResponse>> getHeroBanners() {
        return new ApiResponse<>(true, "OK", homeService.getHeroBanners());
    }

    @GetMapping("/curated-picks")
    public ApiResponse<List<ProductCard>> getCuratedPicks() {
        return new ApiResponse<>(true, "OK", homeService.getCuratedPicks());
    }

    @GetMapping("/categories")
    public ApiResponse<List<CategoryResponse>> getCategories() {
        return new ApiResponse<>(true, "OK", homeService.getCategories());
    }
}
