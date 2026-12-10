package babyshop.dto.giftbox;

import java.math.BigDecimal;

public record GiftBoxCalculation(

    BigDecimal itemsTotalPrice,

    BigDecimal effectivePrice,

    BigDecimal savingsAmount,

    int savingsPercentage,

    int discountPercentage,

    int availableStock,

    boolean allItemsEligible,

    boolean inStock,

    boolean purchasable,

    int effectivePreparationDays

) {}