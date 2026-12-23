package ecommerce_api.dto.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.annotation.JsonNaming;

@Data
@JsonNaming(PropertyNamingStrategies.LowerCamelCaseStrategy.class)
public class RegisterRequest {

    @Schema(example = "Mehrali", requiredMode = Schema.RequiredMode.REQUIRED)
    private String firstName;

    @Schema(example = "Babayev", requiredMode = Schema.RequiredMode.REQUIRED)
    private String lastName;

    @Schema(example = "mehrali@test.com", format = "email", requiredMode = Schema.RequiredMode.REQUIRED)
    private String email;

    @Schema(example = "Password123", minLength = 8, requiredMode = Schema.RequiredMode.REQUIRED)
    private String password;
}
