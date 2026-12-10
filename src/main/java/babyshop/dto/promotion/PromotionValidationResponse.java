package babyshop.dto.promotion;

import java.math.BigDecimal;

import babyshop.enums.DiscountType;
import babyshop.enums.PromotionType;

public record PromotionValidationResponse(

    boolean valid,

    Long promotionId,

    String promotionName,

    String code,

    PromotionType promotionType,

    DiscountType discountType,

    BigDecimal discountValue,

    BigDecimal cartProductAmount,

    BigDecimal eligibleAmount,

    BigDecimal discountAmount,

    BigDecimal remainingMinimumAmount,

    String errorCode,

    String message

) {}