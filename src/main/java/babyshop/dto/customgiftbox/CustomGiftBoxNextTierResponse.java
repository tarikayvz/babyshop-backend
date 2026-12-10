package babyshop.dto.customgiftbox;

import java.math.BigDecimal;

public record CustomGiftBoxNextTierResponse(

    Long tierId,

    String name,

    int minQuantity,

    int remainingQuantity,

    BigDecimal discountPercentage

) {}