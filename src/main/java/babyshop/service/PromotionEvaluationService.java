package babyshop.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.promotion.PromotionCartLine;
import babyshop.dto.promotion.PromotionValidationResponse;

import babyshop.entity.Promotion;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PromotionEvaluationService {

    private final PromotionEligibilityService eligibilityService;
    private final PromotionDiscountService discountService;

    private static final BigDecimal ZERO =
        BigDecimal.ZERO.setScale(2);

    public PromotionValidationResponse evaluate(
        Promotion promotion,
        Long userId,
        List<PromotionCartLine> lines,
        Instant now
    ) {

        BigDecimal cartAmount = calculateCartAmount(lines);

        String error = eligibilityService.validateEligibility(
            promotion, userId, now
        );

        if (error != null) {

            return invalid(
                promotion,
                cartAmount,
                ZERO,
                ZERO,
                error
            );
        }

        BigDecimal eligibleAmount =
            eligibilityService.calculateEligibleAmount(
                promotion, lines
            );

        if (eligibleAmount.signum() <= 0) {

            return invalid(
                promotion,
                cartAmount,
                eligibleAmount,
                ZERO,
                "NO_ELIGIBLE_PRODUCTS"
            );
        }

        BigDecimal remaining = promotion
            .getMinimumOrderAmount()
            .subtract(cartAmount)
            .max(ZERO);

        if (remaining.signum() > 0) {

            return invalid(
                promotion,
                cartAmount,
                eligibleAmount,
                remaining,
                "MINIMUM_ORDER_AMOUNT_NOT_REACHED"
            );
        }

        BigDecimal discount =
            discountService.calculateDiscount(
                promotion,
                eligibleAmount
            );

        if (discount.signum() <= 0) {

            return invalid(
                promotion,
                cartAmount,
                eligibleAmount,
                ZERO,
                "ZERO_DISCOUNT"
            );
        }

        return new PromotionValidationResponse(
            true,
            promotion.getId(),
            promotion.getName(),
            promotion.getCode(),
            promotion.getPromotionType(),
            promotion.getDiscountType(),
            promotion.getDiscountValue(),
            cartAmount,
            eligibleAmount,
            discount,
            ZERO,
            null,
            "Kampanya uygulanabilir."
        );
    }

    public BigDecimal calculateCartAmount(
        List<PromotionCartLine> lines
    ) {

        return lines.stream()
            .map(PromotionCartLine::netAmount)
            .reduce(ZERO, BigDecimal::add)
            .setScale(2, RoundingMode.HALF_UP);
    }

    private PromotionValidationResponse invalid(
        Promotion promotion,
        BigDecimal cartAmount,
        BigDecimal eligibleAmount,
        BigDecimal remaining,
        String errorCode
    ) {

        return new PromotionValidationResponse(
            false,
            promotion.getId(),
            promotion.getName(),
            promotion.getCode(),
            promotion.getPromotionType(),
            promotion.getDiscountType(),
            promotion.getDiscountValue(),
            cartAmount,
            eligibleAmount,
            ZERO,
            remaining,
            errorCode,
            getErrorMessage(errorCode)
        );
    }

    private String getErrorMessage(String code) {

        return switch (code) {

            case "PROMOTION_NOT_AVAILABLE" ->
                "Kampanya su anda kullanilamiyor.";

            case "PROMOTION_USAGE_LIMIT_REACHED" ->
                "Kampanya kullanim limiti dolmus.";

            case "CUSTOMER_USAGE_LIMIT_REACHED" ->
                "Kisisel kullanim limitiniz dolmus.";

            case "FIRST_ORDER_ONLY" ->
                "Kampanya sadece ilk sipariste gecerlidir.";

            case "NO_ELIGIBLE_PRODUCTS" ->
                "Sepette kampanyaya uygun urun yok.";

            case "MINIMUM_ORDER_AMOUNT_NOT_REACHED" ->
                "Minimum sepet tutarina ulasilmadi.";

            case "ZERO_DISCOUNT" ->
                "Indirim uygulanamadi.";

            default -> "Kampanya gecersiz.";
        };
    }
}