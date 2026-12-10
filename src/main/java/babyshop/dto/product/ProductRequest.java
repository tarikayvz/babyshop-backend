package babyshop.dto.product;

import java.math.BigDecimal;

import jakarta.validation.constraints.*;

public record ProductRequest(

    @NotNull
    @Positive
    Long categoryId,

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
    @Size(max = 255)
    String seoTitle,
    @Size(max = 500)
    String seoDescription,

    @NotNull
    @DecimalMin("0.01")
    @Digits(integer = 10, fraction = 2)
    BigDecimal price,

    @DecimalMin("0.01")
    @Digits(integer = 10, fraction = 2)
    BigDecimal salePrice,

    @NotNull
    @PositiveOrZero
    Integer stockQuantity,

    @NotNull
    Boolean featured,

    @NotNull
    Boolean giftBoxEligible,

    @NotNull
    Boolean handmade,

    @NotNull
    @PositiveOrZero
    Integer preparationDays

) {}