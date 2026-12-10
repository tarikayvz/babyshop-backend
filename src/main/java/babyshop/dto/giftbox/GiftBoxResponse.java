package babyshop.dto.giftbox;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import babyshop.enums.GiftBoxStatus;

public record GiftBoxResponse(

    Long id,

    String name,

    String slug,

    String sku,

    String shortDescription,

    String description,

    BigDecimal price,

    BigDecimal salePrice,

    BigDecimal effectivePrice,

    BigDecimal itemsTotalPrice,

    BigDecimal savingsAmount,

    int savingsPercentage,

    int discountPercentage,

    GiftBoxStatus status,

    boolean featured,

    int preparationDays,

    int effectivePreparationDays,

    int availableStock,

    boolean allItemsEligible,

    boolean inStock,

    boolean purchasable,

    int itemCount,

    int totalQuantity,

    String primaryImageUrl,

    List<GiftBoxImageResponse> images,

    List<GiftBoxItemResponse> items,

    Instant createdAt,

    Instant updatedAt

) {}