package ecommerce_api.controller;

import ecommerce_api.dto.ApiResponse;
import ecommerce_api.dto.catalog.FlashSaleResponse;
import ecommerce_api.dto.catalog.NotifyRequest;
import ecommerce_api.dto.catalog.UpcomingFlashSaleResponse;
import ecommerce_api.service.FlashSaleService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Flash Sales")
@RestController
@RequestMapping("/api/flash-sales")
@RequiredArgsConstructor
public class FlashSaleController {

    private final FlashSaleService flashSaleService;

    @GetMapping("/active")
    public ApiResponse<FlashSaleResponse> getActive() {
        return new ApiResponse<>(true, "OK", flashSaleService.getActive());
    }

    @GetMapping("/upcoming")
    public ApiResponse<List<UpcomingFlashSaleResponse>> getUpcoming() {
        return new ApiResponse<>(true, "OK", flashSaleService.getUpcoming());
    }

    @PostMapping("/{id}/notify")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<Void> notifyMe(@PathVariable Long id,
                                      @RequestBody(required = false) NotifyRequest request) {
        flashSaleService.notifyMe(id, request);
        return new ApiResponse<>(true, "You will be notified when the sale starts", null);
    }
}
