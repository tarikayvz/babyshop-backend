package babyshop.dto.customgiftbox;

import jakarta.validation.constraints.*;

public record CustomGiftBoxItemRequest(

    @NotNull
    @Positive
    Long productId,

    @Positive
    Long variantId,

    @NotNull
    @Min(1)
    @Max(100)
    Integer quantity

) {}