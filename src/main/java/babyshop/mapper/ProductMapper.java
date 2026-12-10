package babyshop.mapper;

import java.math.BigDecimal;
import java.math.RoundingMode;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import babyshop.entity.ProductImage;
import java.util.Objects;
import java.util.Set;

import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import babyshop.dto.product.ProductResponse;
import babyshop.dto.image.ProductImageResponse;

import babyshop.dto.variant.ProductOptionResponse;
import babyshop.dto.variant.ProductVariantResponse;

import babyshop.entity.Product;
import babyshop.entity.ProductVariant;

import babyshop.repository.ProductImageRepository;
import babyshop.repository.ProductOptionRepository;
import babyshop.repository.ProductOptionValueRepository;
import babyshop.repository.ProductVariantRepository;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class ProductMapper {

    private final ProductImageRepository imageRepository;

    private final ProductOptionRepository optionRepository;

    private final ProductOptionValueRepository valueRepository;

    private final ProductVariantRepository variantRepository;

    private final ProductImageMapper imageMapper;

    private final ProductOptionMapper optionMapper;

    private final ProductVariantMapper variantMapper;

    // ==========================================
    // ADMIN RESPONSE
    // ==========================================

    public ProductResponse toResponse(Product product) {

        return mapProduct(product, true);
    }

    // ==========================================
    // PUBLIC RESPONSE
    // ==========================================

    public ProductResponse toPublicResponse(Product product) {

        return mapProduct(product, false);
    }

    // ==========================================
    // MAP PRODUCT
    // ==========================================

    private ProductResponse mapProduct(
            Product product,
            boolean admin) {

        Long productId = product.getId();
        return mapProduct(product, admin,
            imageRepository.findByProductIdOrderBySortOrderAscIdAsc(productId),
            product.isHasVariants()
                ? variantRepository.findByProductIdOrderByIdAsc(productId)
                : List.of());
    }

    public Page<ProductResponse> mapPage(Page<Product> page, boolean admin) {
        if (page.isEmpty()) {
            return page.map(product -> mapProduct(product, admin));
        }
        List<Long> ids = page.getContent().stream().map(Product::getId).toList();
        List<Long> variantIds = page.getContent().stream()
            .filter(Product::isHasVariants).map(Product::getId).toList();

        Map<Long, List<ProductImage>> imagesByProduct =
            imageRepository.findForProductIds(ids).stream()
                .collect(Collectors.groupingBy(image -> image.getProduct().getId()));

        Map<Long, List<ProductVariant>> variantsByProduct = variantIds.isEmpty()
            ? Map.of()
            : variantRepository.findForProductIds(variantIds).stream()
                .collect(Collectors.groupingBy(variant -> variant.getProduct().getId()));

        return page.map(product -> mapProduct(product, admin,
            imagesByProduct.getOrDefault(product.getId(), List.of()),
            variantsByProduct.getOrDefault(product.getId(), List.of())));
    }

    private ProductResponse mapProduct(
            Product product, boolean admin,
            List<ProductImage> productImages,
            List<ProductVariant> allVariants) {

        Long productId = product.getId();

        List<ProductImageResponse> images = productImages.stream()
            .map(imageMapper::toResponse).toList();

        String primaryImageUrl = images.stream()
            .filter(ProductImageResponse::primaryImage)
            .map(ProductImageResponse::imageUrl)
            .findFirst().orElse(null);

        List<ProductVariant> activeVariants =
                allVariants.stream()
                    .filter(ProductVariant::isActive)
                    .toList();

        List<ProductVariant> visibleVariants =
                admin ? allVariants : activeVariants;

        List<ProductVariantResponse> variants =
                visibleVariants.stream()
                    .map(variantMapper::toResponse)
                    .toList();

        Set<Long> visibleValueIds =
                visibleVariants.stream()
                    .flatMap(variant ->
                        variant.getOptionValues().stream()
                    )
                    .map(value -> value.getId())
                    .collect(Collectors.toSet());

        List<ProductOptionResponse> options =
                optionRepository
                    .findByProductIdOrderBySortOrderAscIdAsc(
                        productId
                    )
                    .stream()
                    .map(option -> {

                        var values = valueRepository
                            .findByOptionIdOrderBySortOrderAscIdAsc(
                                option.getId()
                            )
                            .stream()
                            .filter(value ->
                                admin || visibleValueIds
                                    .contains(value.getId())
                            )
                            .toList();

                        if (!admin && values.isEmpty()) {

                            return null;
                        }

                        return optionMapper.toResponse(
                                option,
                                values
                        );
                    })
                    .filter(Objects::nonNull)
                    .toList();

        // ======================================
        // DEFAULT PRODUCT VALUES
        // ======================================

        BigDecimal price = product.getPrice();

        BigDecimal salePrice = product.getSalePrice();

        BigDecimal effectivePrice =
                product.getEffectivePrice();

        BigDecimal minPrice = effectivePrice;

        BigDecimal maxPrice = effectivePrice;

        long totalStock = product.getStockQuantity();

        boolean discounted = salePrice != null;

        int discountPercentage =
                calculateDiscount(price, salePrice);

        // ======================================
        // VARIANT PRICE AND STOCK
        // ======================================

        if (product.isHasVariants()) {

            ProductVariant cheapestVariant =
                    activeVariants.stream()
                        .min(
                            Comparator
                                .comparing(
                                    ProductVariant::getEffectivePrice
                                )
                                .thenComparing(
                                    ProductVariant::getId
                                )
                        )
                        .orElse(null);

            totalStock = activeVariants.stream()
                    .mapToLong(
                        ProductVariant::getStockQuantity
                    )
                    .sum();

            discounted = activeVariants.stream()
                    .anyMatch(
                        variant ->
                            variant.getSalePrice() != null
                    );

            if (cheapestVariant != null) {

                price = cheapestVariant.getPrice();

                salePrice = cheapestVariant.getSalePrice();

                effectivePrice =
                        cheapestVariant.getEffectivePrice();

                minPrice = effectivePrice;

                maxPrice = activeVariants.stream()
                        .map(ProductVariant::getEffectivePrice)
                        .max(BigDecimal::compareTo)
                        .orElse(minPrice);

                discountPercentage =
                        calculateDiscount(price, salePrice);

            } else {

                price = null;

                salePrice = null;

                effectivePrice = null;

                minPrice = null;

                maxPrice = null;

                discountPercentage = 0;
            }
        }

        int stockQuantity = (int) Math.min(
                totalStock,
                Integer.MAX_VALUE
        );

        // ======================================
        // RESPONSE
        // ======================================

        return new ProductResponse(

                product.getId(),

                product.getCategory().getId(),

                product.getCategory().getName(),

                product.getName(),

                product.getSlug(),

                product.getSku(),

                product.getShortDescription(),

                product.getDescription(),
                product.getSeoTitle(),
                product.getSeoDescription(),

                admin ? product.getPrice() : price,

                admin ? product.getSalePrice() : salePrice,

                admin
                    ? product.getEffectivePrice()
                    : effectivePrice,

                admin
                    ? calculateDiscount(
                        product.getPrice(),
                        product.getSalePrice()
                    )
                    : discountPercentage,

                admin
                    ? product.getStockQuantity()
                    : stockQuantity,

                totalStock > 0,

                product.getStatus(),

                product.isFeatured(),

                product.isGiftBoxEligible(),

                product.isHandmade(),

                product.getPreparationDays(),

                primaryImageUrl,

                images,

                product.isHasVariants(),

                minPrice,

                maxPrice,

                totalStock,

                discounted,

                options,

                variants,

                product.getCreatedAt(),

                product.getUpdatedAt()
        );
    }

    // ==========================================
    // DISCOUNT CALCULATION
    // ==========================================

    private int calculateDiscount(
            BigDecimal price,
            BigDecimal salePrice) {

        if (price == null || salePrice == null) {

            return 0;
        }

        return price.subtract(salePrice)
                .multiply(BigDecimal.valueOf(100))
                .divide(
                        price,
                        0,
                        RoundingMode.DOWN
                )
                .intValue();
    }
}