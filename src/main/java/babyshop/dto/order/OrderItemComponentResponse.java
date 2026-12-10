package babyshop.dto.order;

import java.math.BigDecimal;
import java.util.List;

import babyshop.dto.variant.VariantSelectedOptionResponse;

public record OrderItemComponentResponse(

    Long id,

    Long productId,

    Long variantId,

    String productName,

    String productSlug,

    String sku,

    String imageUrl,

    int quantityPerBox,

    int totalQuantity,

    BigDecimal unitPrice,

    BigDecimal totalPrice,

    List<VariantSelectedOptionResponse> selectedOptions

) {
}