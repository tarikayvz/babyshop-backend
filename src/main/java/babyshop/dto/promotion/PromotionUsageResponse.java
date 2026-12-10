package babyshop.dto.promotion;

import java.math.BigDecimal;
import java.time.Instant;

import babyshop.enums.PromotionUsageStatus;

public record PromotionUsageResponse(

    Long id,

    Long promotionId,

    Long userId,

    Long orderId,

    String orderNumber,

    String promotionName,

    String promotionCode,

    BigDecimal discountAmount,

    BigDecimal eligibleAmount,

    PromotionUsageStatus status,

    Instant reservedAt,

    Instant consumedAt,

    Instant releasedAt,

    String releaseReason,

    Instant createdAt,

    Instant updatedAt

) {}