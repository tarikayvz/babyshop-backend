package babyshop.dto.promotion;

import java.math.BigDecimal;

public record PromotionCartLine(

    Long cartItemId,

    Long productId,

    Long categoryId,

    BigDecimal netAmount

) {}