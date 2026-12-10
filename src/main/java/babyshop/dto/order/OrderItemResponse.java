package babyshop.dto.order;

import java.math.BigDecimal;
import java.util.List;

import babyshop.enums.CartItemType;
import babyshop.dto.variant.VariantSelectedOptionResponse;

public record OrderItemResponse(

    Long id,

    CartItemType itemType,

    Long productId,

    Long variantId,

    Long giftBoxId,

    String name,

    String slug,

    String sku,

    String imageUrl,

    int quantity,

    BigDecimal originalUnitPrice,

    BigDecimal unitPrice,

    BigDecimal discountAmount,

    BigDecimal packagingFee,

    BigDecimal totalPrice,

    int preparationDays,

    List<VariantSelectedOptionResponse> selectedOptions,

    List<OrderItemComponentResponse> components,

    BigDecimal promotionDiscountAmount

) {}