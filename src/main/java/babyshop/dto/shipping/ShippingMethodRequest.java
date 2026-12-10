package babyshop.dto.shipping;

import java.math.BigDecimal;

import jakarta.validation.constraints.*;

public record ShippingMethodRequest(

        @NotNull
        @Positive
        Long carrierId,

        @NotBlank
        @Size(max = 100)
        String name,

        @NotBlank
        @Size(max = 50)
        @Pattern(regexp = "^[A-Za-z0-9_-]+$")
        String code,

        @Size(max = 500)
        String description,

        @NotNull
        @DecimalMin("0.00")
        @Digits(integer = 10, fraction = 2)
        BigDecimal price,

        @DecimalMin("0.01")
        @Digits(integer = 10, fraction = 2)
        BigDecimal freeShippingThreshold,

        @NotNull
        @Min(1)
        @Max(365)
        Integer minDeliveryDays,

        @NotNull
        @Min(1)
        @Max(365)
        Integer maxDeliveryDays,

        @NotNull
        @Min(0)
        Integer sortOrder

) {
}