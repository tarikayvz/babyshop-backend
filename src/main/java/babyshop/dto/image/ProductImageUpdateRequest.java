package babyshop.dto.image;

import jakarta.validation.constraints.*;

public record ProductImageUpdateRequest(

    @Size(max = 255)
    String altText,

    @NotNull
    @PositiveOrZero
    Integer sortOrder

) {}