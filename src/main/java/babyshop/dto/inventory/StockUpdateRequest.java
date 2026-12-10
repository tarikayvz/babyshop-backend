package babyshop.dto.inventory;

import jakarta.validation.constraints.*;

import babyshop.enums.StockOperation;

public record StockUpdateRequest(

    @Positive
    Long variantId,

    @NotNull
    StockOperation operation,

    @NotNull
    @PositiveOrZero
    Integer quantity,

    @NotBlank
    @Size(max = 500)
    String reason

) {}