package babyshop.dto.promotion;

import java.math.BigDecimal;
import java.util.Map;

import babyshop.enums.PromotionStatus;
import babyshop.enums.PromotionUsageStatus;

public record PromotionStatisticsResponse(

    long totalPromotions,

    long activePromotions,

    long draftPromotions,

    long inactivePromotions,

    long archivedPromotions,

    long totalCoupons,

    long totalAutomaticPromotions,

    long totalUsages,

    long reservedUsages,

    long consumedUsages,

    long releasedUsages,

    BigDecimal totalConsumedDiscount,

    BigDecimal totalReservedDiscount,

    Map<PromotionStatus, Long> statusDistribution,

    Map<PromotionUsageStatus, Long> usageDistribution

) {}