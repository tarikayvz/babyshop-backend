package babyshop.dto.customgiftbox;

import java.math.BigDecimal;

public record CustomGiftBoxPublicTierResponse(

    Long id,

    String name,

    int minQuantity,

    BigDecimal discountPercentage

) {}