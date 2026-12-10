package babyshop.dto.giftbox;

import java.math.BigDecimal;

import jakarta.validation.constraints.*;

public record GiftBoxRequest(

    @NotBlank
    @Size(max = 200)
    String name,

    @NotBlank
    @Size(max = 100)
    @Pattern(regexp = "[A-Za-z0-9_-]+")
    String sku,

    @Size(max = 500)
    String shortDescription,

    @Size(max = 20000)
    String description,

    @NotNull
    @DecimalMin("0.01")
    @Digits(integer = 10, fraction = 2)
    BigDecimal price,

    @DecimalMin("0.01")
    @Digits(integer = 10, fraction = 2)
    BigDecimal salePrice,

    @NotNull
    Boolean featured,

    @NotNull
    @PositiveOrZero
    Integer preparationDays

) {}