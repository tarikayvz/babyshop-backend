package babyshop.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

import org.springframework.stereotype.Service;

import babyshop.entity.Promotion;

import babyshop.enums.DiscountType;

@Service
public class PromotionDiscountService {

    public BigDecimal calculateDiscount(
        Promotion promotion,
        BigDecimal eligibleAmount
    ) {

        if (
            eligibleAmount == null
            || eligibleAmount.signum() <= 0
        ) {
            return BigDecimal.ZERO.setScale(2);
        }

        BigDecimal discount;

        if (
            promotion.getDiscountType()
                == DiscountType.PERCENTAGE
        ) {

            discount = eligibleAmount
                .multiply(promotion.getDiscountValue())
                .divide(
                    BigDecimal.valueOf(100),
                    2,
                    RoundingMode.HALF_UP
                );

        } else {

            discount = promotion.getDiscountValue();
        }

        if (promotion.getMaximumDiscountAmount() != null) {

            discount = discount.min(
                promotion.getMaximumDiscountAmount()
            );
        }

        discount = discount.min(eligibleAmount);

        return discount
            .max(BigDecimal.ZERO)
            .setScale(2, RoundingMode.DOWN);
    }
}