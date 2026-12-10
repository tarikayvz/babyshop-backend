package babyshop.dto.customgiftbox;

import java.math.BigDecimal;
import java.util.List;

import babyshop.dto.variant.ProductOptionResponse;
import babyshop.dto.variant.ProductVariantResponse;

public record CustomGiftBoxProductResponse(

    Long id,

    Long categoryId,

    String categoryName,

    String name,

    String slug,

    String shortDescription,

    String primaryImageUrl,

    boolean hasVariants,

    BigDecimal minPrice,

    BigDecimal maxPrice,

    long totalStock,

    int preparationDays,

    List<ProductOptionResponse> options,

    List<ProductVariantResponse> variants

) {}