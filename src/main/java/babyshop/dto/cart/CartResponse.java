package babyshop.dto.cart;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import babyshop.dto.promotion.CartPromotionResponse;

public record CartResponse(

    Long id,

    int itemCount,

    long totalQuantity,

    long totalProductQuantity,

    BigDecimal subtotal,

    BigDecimal discountAmount,

    BigDecimal packagingFee,

    BigDecimal totalPrice,

    int preparationDays,

    boolean empty,

    boolean checkoutAllowed,

    List<CartItemResponse> items,

    List<CartIssueResponse> issues,

    Instant createdAt,

    Instant updatedAt,

    BigDecimal productDiscountAmount,

    BigDecimal promotionDiscountAmount,

    CartPromotionResponse promotion

) {}