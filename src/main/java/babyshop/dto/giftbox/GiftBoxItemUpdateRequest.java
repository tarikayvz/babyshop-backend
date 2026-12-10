package babyshop.dto.giftbox;

import jakarta.validation.constraints.*;

public record GiftBoxItemUpdateRequest(

    @NotNull
    @Min(1)
    @Max(100)
    Integer quantity,

    @NotNull
    @PositiveOrZero
    Integer sortOrder

) {}