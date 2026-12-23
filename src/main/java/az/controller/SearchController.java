package ecommerce_api.controller;

import ecommerce_api.dto.ApiResponse;
import ecommerce_api.dto.Paged;
import ecommerce_api.dto.catalog.SearchResponse;
import ecommerce_api.service.ProductService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Search")
@RestController
@RequestMapping("/api/search")
@RequiredArgsConstructor
public class SearchController {

    private final ProductService productService;

    @GetMapping
    public ApiResponse<SearchResponse> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer limit) {

        Paged<SearchResponse> result = productService.search(q, page, limit);
        String message = result.data().items().isEmpty() ? "No results found" : "OK";
        return new ApiResponse<>(true, message, result.data(), result.pagination());
    }
}
