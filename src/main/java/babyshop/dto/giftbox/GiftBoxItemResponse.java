package babyshop.dto.giftbox;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import babyshop.dto.variant.VariantSelectedOptionResponse;

public record GiftBoxItemResponse(

    Long id,

    Long productId,

    String productName,

    String productSlug,

    Long variantId,

    String sku,

    int quantity,

    BigDecimal unitPrice,

    BigDecimal totalPrice,

    int stockQuantity,

    boolean available,

    String imageUrl,

    int sortOrder,

    List<VariantSelectedOptionResponse> selectedOptions,

    Instant createdAt

) {}