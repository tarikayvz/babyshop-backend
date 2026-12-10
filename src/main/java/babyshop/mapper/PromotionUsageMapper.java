package babyshop.mapper;

import org.springframework.stereotype.Component;

import babyshop.dto.promotion.PromotionUsageResponse;

import babyshop.entity.PromotionUsage;

@Component
public class PromotionUsageMapper {

    public PromotionUsageResponse toResponse(
        PromotionUsage usage
    ) {

        return new PromotionUsageResponse(

            usage.getId(),

            usage.getPromotion().getId(),

            usage.getUser().getId(),

            usage.getOrder().getId(),

            usage.getOrder().getOrderNumber(),

            usage.getPromotionName(),

            usage.getPromotionCode(),

            usage.getDiscountAmount(),

            usage.getEligibleAmount(),

            usage.getStatus(),

            usage.getReservedAt(),

            usage.getConsumedAt(),

            usage.getReleasedAt(),

            usage.getReleaseReason(),

            usage.getCreatedAt(),

            usage.getUpdatedAt()
        );
    }
}