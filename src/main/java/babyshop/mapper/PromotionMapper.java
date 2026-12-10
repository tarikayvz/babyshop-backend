package babyshop.mapper;

import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Component;

import babyshop.dto.promotion.PromotionResponse;

import babyshop.entity.Promotion;

@Component
public class PromotionMapper {

    public PromotionResponse toResponse(

        Promotion promotion,

        List<Long> productIds,

        List<Long> categoryIds,

        long reservedCount,

        long consumedCount,

        long releasedCount

    ) {

        Instant now = Instant.now();

        long allocatedCount =
            reservedCount + consumedCount;

        Long remainingUsageCount = null;

        if (promotion.getTotalUsageLimit() != null) {

            remainingUsageCount = Math.max(
                0L,
                promotion.getTotalUsageLimit().longValue()
                    - allocatedCount
            );
        }

        boolean available =
            promotion.isAvailable(now)
            && (
                remainingUsageCount == null
                || remainingUsageCount > 0
            );

        return new PromotionResponse(

            promotion.getId(),

            promotion.getName(),

            promotion.getDescription(),

            promotion.getCode(),

            promotion.getPromotionType(),

            promotion.getDiscountType(),

            promotion.getDiscountValue(),

            promotion.getMinimumOrderAmount(),

            promotion.getMaximumDiscountAmount(),

            promotion.getScope(),

            promotion.getStatus(),

            promotion.getStartsAt(),

            promotion.getEndsAt(),

            promotion.getTotalUsageLimit(),

            promotion.getPerCustomerUsageLimit(),

            promotion.isFirstOrderOnly(),

            promotion.getPriority(),

            productIds == null
                ? List.of()
                : List.copyOf(productIds),

            categoryIds == null
                ? List.of()
                : List.copyOf(categoryIds),

            reservedCount,

            consumedCount,

            releasedCount,

            remainingUsageCount,

            available,

            promotion.isExpired(now),

            promotion.getCreatedBy() == null
                ? null
                : promotion.getCreatedBy().getId(),

            promotion.getCreatedAt(),

            promotion.getUpdatedAt()
        );
    }
}