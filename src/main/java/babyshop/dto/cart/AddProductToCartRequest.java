package babyshop.dto.cart;

import jakarta.validation.constraints.*;

public record AddProductToCartRequest(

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