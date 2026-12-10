package babyshop.dto.variant;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record ProductVariantResponse(

    Long id,
    Long productId,
    String sku,

    BigDecimal price,
    BigDecimal salePrice,
    BigDecimal effectivePrice,

    int discountPercentage,
    int stockQuantity,

    boolean inStock,
    boolean active,

    List<VariantSelectedOptionResponse> selectedOptions,

    Instant createdAt,
    Instant updatedAt

) {}