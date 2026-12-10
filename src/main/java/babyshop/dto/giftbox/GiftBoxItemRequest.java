package babyshop.dto.giftbox;

import jakarta.validation.constraints.*;

public record GiftBoxItemRequest(

    @NotNull
    @Positive
    Long productId,

    @Positive
    Long variantId,

    @NotNull
    @Min(1)
    @Max(100)
    Integer quantity,

    @NotNull
    @PositiveOrZero
    Integer sortOrder

) {}