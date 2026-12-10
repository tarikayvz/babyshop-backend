package babyshop.dto.cart;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import babyshop.enums.CartItemType;

import babyshop.dto.variant.VariantSelectedOptionResponse;

public record CartItemResponse(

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

    boolean available,

    List<VariantSelectedOptionResponse> selectedOptions,

    List<CartItemComponentResponse> components,

    List<CartIssueResponse> issues,

    Instant createdAt,

    Instant updatedAt

) {}