package babyshop.dto.promotion;

import java.math.BigDecimal;

import babyshop.enums.DiscountType;
import babyshop.enums.PromotionType;

public record AppliedPromotionResponse(

    Long promotionId,

    String promotionName,

    String code,

    PromotionType promotionType,

    DiscountType discountType,

    BigDecimal eligibleAmount,

    BigDecimal discountAmount

) {}