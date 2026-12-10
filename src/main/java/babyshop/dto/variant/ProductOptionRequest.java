package babyshop.dto.variant;

import jakarta.validation.constraints.*;

public record ProductOptionRequest(

    @NotBlank
    @Size(max = 100)
    String name,

    @NotNull
    @PositiveOrZero
    Integer sortOrder

) {}