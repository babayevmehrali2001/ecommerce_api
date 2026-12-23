package ecommerce_api.dto.catalog;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class NotifyRequest {

    @Schema(example = "mehrali@test.com", format = "email", requiredMode = Schema.RequiredMode.REQUIRED)
    private String email;
}
