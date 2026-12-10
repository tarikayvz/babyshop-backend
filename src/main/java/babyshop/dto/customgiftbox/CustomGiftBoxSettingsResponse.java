package babyshop.dto.customgiftbox;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record CustomGiftBoxSettingsResponse(

    Long id,

    boolean enabled,

    int minItems,

    int maxItems,

    BigDecimal packagingFee,

    int preparationDays,

    boolean allowDiscountedProducts,

    List<CustomGiftBoxDiscountTierResponse> discountTiers,

    Instant createdAt,

    Instant updatedAt

) {}