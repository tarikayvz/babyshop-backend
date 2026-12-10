package babyshop.dto.promotion;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import babyshop.enums.DiscountType;
import babyshop.enums.PromotionScope;
import babyshop.enums.PromotionStatus;
import babyshop.enums.PromotionType;

public record PromotionResponse(

    Long id,

    String name,

    String description,

    String code,

    PromotionType promotionType,

    DiscountType discountType,

    BigDecimal discountValue,

    BigDecimal minimumOrderAmount,

    BigDecimal maximumDiscountAmount,

    PromotionScope scope,

    PromotionStatus status,

    Instant startsAt,

    Instant endsAt,

    Integer totalUsageLimit,

    Integer perCustomerUsageLimit,

    boolean firstOrderOnly,

    int priority,

    List<Long> productIds,

    List<Long> categoryIds,

    long reservedCount,

    long consumedCount,

    long releasedCount,

    Long remainingUsageCount,

    boolean available,

    boolean expired,

    Long createdById,

    Instant createdAt,

    Instant updatedAt

) {}