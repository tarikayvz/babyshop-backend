package babyshop.dto.promotion;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import jakarta.validation.constraints.*;

import babyshop.enums.DiscountType;
import babyshop.enums.PromotionScope;
import babyshop.enums.PromotionType;

public record PromotionRequest(

    @NotBlank
    @Size(max = 150)
    String name,

    @Size(max = 3000)
    String description,

    @Size(max = 50)
    String code,

    @NotNull
    PromotionType promotionType,

    @NotNull
    DiscountType discountType,

    @NotNull
    @DecimalMin("0.01")
    @Digits(integer = 12, fraction = 2)
    BigDecimal discountValue,

    @DecimalMin("0.00")
    @Digits(integer = 12, fraction = 2)
    BigDecimal minimumOrderAmount,

    @DecimalMin("0.01")
    @Digits(integer = 12, fraction = 2)
    BigDecimal maximumDiscountAmount,

    @NotNull
    PromotionScope scope,

    @NotNull
    Instant startsAt,

    Instant endsAt,

    @Positive
    Integer totalUsageLimit,

    @Positive
    Integer perCustomerUsageLimit,

    Boolean firstOrderOnly,

    @PositiveOrZero
    Integer priority,

    @Size(max = 1000)
    List<@NotNull @Positive Long> productIds,

    @Size(max = 1000)
    List<@NotNull @Positive Long> categoryIds

) {}