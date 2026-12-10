package babyshop.dto.cart;

import jakarta.validation.constraints.*;

public record UpdateCartItemQuantityRequest(

    @NotNull
    @Min(1)
    @Max(100)
    Integer quantity

) {}