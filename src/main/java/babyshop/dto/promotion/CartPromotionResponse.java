package babyshop.dto.promotion;

import java.math.BigDecimal;

public record CartPromotionResponse(

    String couponCode,

    AppliedPromotionResponse appliedPromotion,

    PromotionValidationResponse validation,

    BigDecimal promotionDiscountAmount,

    boolean couponApplied

) {}