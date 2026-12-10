package babyshop.dto.product;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import babyshop.enums.ProductStatus;

import babyshop.dto.image.ProductImageResponse;
import babyshop.dto.variant.ProductOptionResponse;
import babyshop.dto.variant.ProductVariantResponse;

public record ProductResponse(

    Long id,
    Long categoryId,
    String categoryName,

    String name,
    String slug,
    String sku,

    String shortDescription,
    String description,
    String seoTitle,
    String seoDescription,

    BigDecimal price,
    BigDecimal salePrice,
    BigDecimal effectivePrice,

    int discountPercentage,

    int stockQuantity,
    boolean inStock,

    ProductStatus status,

    boolean featured,
    boolean giftBoxEligible,
    boolean handmade,

    int preparationDays,

    String primaryImageUrl,

    List<ProductImageResponse> images,

    boolean hasVariants,

    BigDecimal minPrice,
    BigDecimal maxPrice,

    long totalStock,

    boolean discounted,

    List<ProductOptionResponse> options,

    List<ProductVariantResponse> variants,

    Instant createdAt,
    Instant updatedAt

) {}