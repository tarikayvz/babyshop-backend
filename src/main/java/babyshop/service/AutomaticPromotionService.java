package babyshop.service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.promotion.PromotionCartLine;
import babyshop.dto.promotion.PromotionValidationResponse;

import babyshop.entity.Promotion;

import babyshop.enums.PromotionStatus;
import babyshop.enums.PromotionType;

import babyshop.repository.PromotionRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AutomaticPromotionService {

    private final PromotionRepository promotionRepository;
    private final PromotionEvaluationService evaluationService;

    public Optional<PromotionValidationResponse> findBestPromotion(
        Long userId,
        List<PromotionCartLine> lines
    ) {

        Instant now = Instant.now();

        List<Promotion> promotions =
            promotionRepository.findAvailablePromotions(
                PromotionType.AUTOMATIC,
                PromotionStatus.ACTIVE,
                now
            );

        PromotionValidationResponse best = null;

        for (Promotion promotion : promotions) {

            PromotionValidationResponse result =
                evaluationService.evaluate(
                    promotion,
                    userId,
                    lines,
                    now
                );

            if (!result.valid()) {
                continue;
            }

            if (
                best == null
                || result.discountAmount().compareTo(
                    best.discountAmount()
                ) > 0
            ) {
                best = result;
            }
        }

        return Optional.ofNullable(best);
    }
}