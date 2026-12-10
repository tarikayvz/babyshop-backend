package babyshop.dto.variant;

import java.math.BigDecimal;
import java.util.List;

import jakarta.validation.constraints.*;

public record ProductVariantRequest(

    @NotBlank
    @Size(max = 100)
    @Pattern(regexp = "[A-Za-z0-9_-]+")
    String sku,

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

    @NotEmpty
    @Size(max = 10)
    List<@NotNull @Positive Long> optionValueIds

) {}