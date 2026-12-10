package babyshop.dto.customgiftbox;

import java.math.BigDecimal;

import jakarta.validation.constraints.*;

public record CustomGiftBoxSettingsRequest(

    @NotNull
    Boolean enabled,

    @NotNull
    @Min(1)
    @Max(100)
    Integer minItems,

    @NotNull
    @Min(1)
    @Max(100)
    Integer maxItems,

    @NotNull
    @DecimalMin("0.00")
    @Digits(integer = 10, fraction = 2)
    BigDecimal packagingFee,

    @NotNull
    @PositiveOrZero
    Integer preparationDays,

    @NotNull
    Boolean allowDiscountedProducts

) {}