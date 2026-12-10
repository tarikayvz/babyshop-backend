package babyshop.dto.variant;

import jakarta.validation.constraints.*;

public record ProductOptionValueRequest(

    @NotBlank
    @Size(max = 100)
    String value,

    @NotNull
    @PositiveOrZero
    Integer sortOrder

) {}