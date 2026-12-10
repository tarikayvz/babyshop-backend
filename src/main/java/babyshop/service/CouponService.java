package babyshop.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.promotion.PromotionCartLine;
import babyshop.dto.promotion.PromotionValidationResponse;

import babyshop.entity.Promotion;

import babyshop.repository.PromotionRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CouponService {

    private final PromotionRepository promotionRepository;
    private final PromotionValidationService validationService;
    private final PromotionEvaluationService evaluationService;

    public PromotionValidationResponse validateCoupon(
        Long userId,
        String rawCode,
        List<PromotionCartLine> lines
    ) {

        String code = validationService.normalizeCode(rawCode);

        Promotion promotion = code == null
            ? null
            : promotionRepository
                .findByCodeIgnoreCase(code)
                .filter(Promotion::isCoupon)
                .orElse(null);

        if (promotion == null) {

            BigDecimal zero = BigDecimal.ZERO.setScale(2);

            return new PromotionValidationResponse(
                false,
                null,
                null,
                code,
                null,
                null,
                null,
                evaluationService.calculateCartAmount(lines),
                zero,
                zero,
                zero,
                "INVALID_COUPON",
                "Kupon kodu bulunamadi."
            );
        }

        return evaluationService.evaluate(
            promotion,
            userId,
            lines,
            Instant.now()
        );
    }
}