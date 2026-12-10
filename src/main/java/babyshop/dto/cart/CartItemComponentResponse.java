package babyshop.dto.cart;

import java.math.BigDecimal;
import java.util.List;

import babyshop.dto.variant.VariantSelectedOptionResponse;

public record CartItemComponentResponse(

    Long productId,

    Long variantId,

    String productName,

    String productSlug,

    String sku,

    String imageUrl,

    int quantity,

    BigDecimal unitPrice,

    BigDecimal totalPrice,

    int stockQuantity,

    boolean available,

    List<VariantSelectedOptionResponse> selectedOptions

) {}