package babyshop.dto.customgiftbox;

import java.math.BigDecimal;
import java.util.List;

public record CustomGiftBoxPublicSettingsResponse(

    boolean enabled,

    int minItems,

    int maxItems,

    BigDecimal packagingFee,

    int preparationDays,

    boolean allowDiscountedProducts,

    List<CustomGiftBoxPublicTierResponse> discountTiers

) {}