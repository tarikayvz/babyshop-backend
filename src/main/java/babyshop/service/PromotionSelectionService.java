package babyshop.service;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.promotion.PromotionCartLine;
import babyshop.dto.promotion.PromotionValidationResponse;
import babyshop.dto.promotion.AppliedPromotionResponse;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PromotionSelectionService {

    private final CouponService couponService;
    private final AutomaticPromotionService automaticService;

    public Optional<PromotionValidationResponse> selectPromotion(
        Long userId,
        String couponCode,
        List<PromotionCartLine> lines
    ) {

        if (couponCode != null && !couponCode.isBlank()) {

            return Optional.of(
                couponService.validateCoupon(
                    userId,
                    couponCode,
                    lines
                )
            );
        }

        return automaticService.findBestPromotion(
            userId,
            lines
        );
    }

    public AppliedPromotionResponse toAppliedPromotion(
        PromotionValidationResponse result
    ) {

        if (result == null || !result.valid()) {
            return null;
        }

        return new AppliedPromotionResponse(
            result.promotionId(),
            result.promotionName(),
            result.code(),
            result.promotionType(),
            result.discountType(),
            result.eligibleAmount(),
            result.discountAmount()
        );
    }
}