package babyshop.dto.favorite;

import java.math.BigDecimal;
import java.time.Instant;

import babyshop.enums.ProductStatus;

public record FavoriteResponse(

    Long id,

    Long productId,

    String productName,

    String slug,

    String sku,

    BigDecimal price,

    BigDecimal salePrice,

    BigDecimal effectivePrice,

    int stockQuantity,

    boolean hasVariants,

    ProductStatus productStatus,

    boolean available,

    Instant createdAt

) {}