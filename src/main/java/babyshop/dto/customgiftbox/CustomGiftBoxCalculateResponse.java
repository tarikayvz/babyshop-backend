package babyshop.dto.customgiftbox;

import java.math.BigDecimal;
import java.util.List;

public record CustomGiftBoxCalculateResponse(

    List<CustomGiftBoxItemResponse> items,

    int itemCount,

    int totalQuantity,

    int minItems,

    int maxItems,

    boolean minimumQuantityReached,

    boolean purchasable,

    BigDecimal originalSubtotal,

    BigDecimal subtotal,

    BigDecimal productSavingsAmount,

    Long appliedTierId,

    String appliedTierName,

    BigDecimal discountPercentage,

    BigDecimal discountAmount,

    BigDecimal packagingFee,

    BigDecimal totalSavingsAmount,

    BigDecimal totalPrice,

    int preparationDays,

    CustomGiftBoxNextTierResponse nextTier

) {}