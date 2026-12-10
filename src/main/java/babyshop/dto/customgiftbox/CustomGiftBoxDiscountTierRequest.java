package babyshop.dto.customgiftbox;

import java.math.BigDecimal;

import jakarta.validation.constraints.*;

public record CustomGiftBoxDiscountTierRequest(

    @NotBlank
    @Size(max = 100)
    String name,

    @NotNull
    @Min(1)
    @Max(100)
    Integer minQuantity,

    @NotNull
    @DecimalMin("0.01")
    @DecimalMax("100.00")
    @Digits(integer = 3, fraction = 2)
    BigDecimal discountPercentage

) {}