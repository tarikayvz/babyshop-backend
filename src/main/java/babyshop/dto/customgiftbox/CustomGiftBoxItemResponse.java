package babyshop.dto.customgiftbox;

import java.math.BigDecimal;
import java.util.List;

import babyshop.dto.variant.VariantSelectedOptionResponse;

public record CustomGiftBoxItemResponse(

    Long productId,

    Long variantId,

    String productName,

    String productSlug,

    String sku,

    String imageUrl,

    int quantity,

    BigDecimal originalUnitPrice,

    BigDecimal unitPrice,

    BigDecimal totalPrice,

    int stockQuantity,

    boolean discounted,

    int preparationDays,

    List<VariantSelectedOptionResponse> selectedOptions

) {}