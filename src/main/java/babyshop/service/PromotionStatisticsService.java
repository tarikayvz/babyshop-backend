package babyshop.service;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;

import babyshop.dto.promotion.PromotionStatisticsResponse;

import babyshop.enums.PromotionStatus;
import babyshop.enums.PromotionType;
import babyshop.enums.PromotionUsageStatus;

import babyshop.repository.PromotionRepository;
import babyshop.repository.PromotionUsageRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PromotionStatisticsService {

    private final PromotionRepository promotionRepository;

    private final PromotionUsageRepository usageRepository;

    @Transactional(
        readOnly = true,
        isolation = Isolation.REPEATABLE_READ
    )
    public PromotionStatisticsResponse getStatistics() {

        Map<PromotionStatus, Long> statusDistribution =
                new EnumMap<>(PromotionStatus.class);

        for (PromotionStatus status : PromotionStatus.values()) {

            statusDistribution.put(
                status,
                promotionRepository.countByStatus(status)
            );
        }

        Map<PromotionUsageStatus, Long> usageDistribution =
                new EnumMap<>(PromotionUsageStatus.class);

        for (PromotionUsageStatus status :
                PromotionUsageStatus.values()) {

            usageDistribution.put(
                status,
                usageRepository.countByStatus(status)
            );
        }

        BigDecimal consumedDiscount = safeAmount(
            usageRepository.sumDiscountByStatus(
                PromotionUsageStatus.CONSUMED
            )
        );

        BigDecimal reservedDiscount = safeAmount(
            usageRepository.sumDiscountByStatus(
                PromotionUsageStatus.RESERVED
            )
        );

        return new PromotionStatisticsResponse(

            promotionRepository.count(),

            statusDistribution.get(PromotionStatus.ACTIVE),

            statusDistribution.get(PromotionStatus.DRAFT),

            statusDistribution.get(PromotionStatus.INACTIVE),

            statusDistribution.get(PromotionStatus.ARCHIVED),

            promotionRepository.countByPromotionType(
                PromotionType.COUPON
            ),

            promotionRepository.countByPromotionType(
                PromotionType.AUTOMATIC
            ),

            usageRepository.count(),

            usageDistribution.get(
                PromotionUsageStatus.RESERVED
            ),

            usageDistribution.get(
                PromotionUsageStatus.CONSUMED
            ),

            usageDistribution.get(
                PromotionUsageStatus.RELEASED
            ),

            consumedDiscount,

            reservedDiscount,

            statusDistribution,

            usageDistribution
        );
    }

    private BigDecimal safeAmount(BigDecimal amount) {

        return amount != null
                ? amount
                : new BigDecimal("0.00");
    }
}