package babyshop.dto.cart;

import jakarta.validation.constraints.*;

public record AddGiftBoxToCartRequest(

    @NotNull
    @Positive
    Long giftBoxId,

    @NotNull
    @Min(1)
    @Max(100)
    Integer quantity

) {}