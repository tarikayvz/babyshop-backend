package babyshop.dto.customgiftbox;

import java.math.BigDecimal;
import java.time.Instant;

public record CustomGiftBoxDiscountTierResponse(

    Long id,

    String name,

    int minQuantity,

    BigDecimal discountPercentage,

    boolean active,

    Instant createdAt,

    Instant updatedAt

) {}