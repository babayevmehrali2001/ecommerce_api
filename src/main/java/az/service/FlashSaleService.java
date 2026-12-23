package ecommerce_api.service;

import ecommerce_api.dto.catalog.FlashSaleResponse;
import ecommerce_api.dto.catalog.NotifyRequest;
import ecommerce_api.dto.catalog.UpcomingFlashSaleResponse;
import ecommerce_api.exception.ApiException;
import ecommerce_api.repository.CatalogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class FlashSaleService {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)*\\.[a-zA-Z]{2,}$");

    private final CatalogRepository catalogRepository;

    @Transactional(readOnly = true)
    public FlashSaleResponse getActive() {
        CatalogRepository.FlashSaleRow sale = catalogRepository.findActiveFlashSale()
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No active flash sale"));

        long secondsLeft = Math.max(0, Duration.between(LocalDateTime.now(), sale.endsAt()).getSeconds());

        return new FlashSaleResponse(
                sale.id(),
                sale.name(),
                sale.startsAt(),
                sale.endsAt(),
                secondsLeft,
                catalogRepository.findFlashSaleItems(sale.id())
        );
    }

    @Transactional(readOnly = true)
    public List<UpcomingFlashSaleResponse> getUpcoming() {
        return catalogRepository.findUpcomingFlashSales();
    }

    @Transactional
    public void notifyMe(Long flashSaleId, NotifyRequest request) {
        String email = request == null || request.getEmail() == null
                ? ""
                : request.getEmail().trim().toLowerCase();

        if (!EMAIL_PATTERN.matcher(email).matches()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid email format");
        }
        if (!catalogRepository.flashSaleExists(flashSaleId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Flash sale not found");
        }
        if (catalogRepository.notifyRequestExists(flashSaleId, email)) {
            throw new ApiException(HttpStatus.CONFLICT, "You are already subscribed to this flash sale");
        }

        catalogRepository.saveNotifyRequest(flashSaleId, email);
    }
}
