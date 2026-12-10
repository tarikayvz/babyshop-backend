package babyshop.mapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import babyshop.dto.customgiftbox.*;
import babyshop.dto.product.ProductResponse;
import babyshop.dto.variant.*;

import babyshop.entity.Product;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class CustomGiftBoxProductMapper {

    private final ProductMapper productMapper;

    public CustomGiftBoxProductResponse toResponse(

            Product product,

            CustomGiftBoxProductFilterRequest filter,

            boolean allowDiscountedProducts) {

        ProductResponse response =

                productMapper.toPublicResponse(product);

        List<ProductVariantResponse> variants =

                response.variants()

                    .stream()

                    .filter(ProductVariantResponse::active)

                    .filter(v -> v.stockQuantity() > 0)

                    .filter(v ->

                        allowDiscountedProducts

                        || v.salePrice() == null
                    )

                    .filter(v -> matchesPrice(

                        v.effectivePrice(),

                        filter
                    ))

                    .toList();

        // ======================================
        // AVAILABLE OPTION VALUES
        // ======================================

        Set<Long> availableValueIds =

                variants.stream()

                    .flatMap(v ->

                        v.selectedOptions().stream()
                    )

                    .map(

                        VariantSelectedOptionResponse::valueId
                    )

                    .collect(Collectors.toSet());

        List<ProductOptionResponse> options =

                response.options()

                    .stream()

                    .map(option ->

                        new ProductOptionResponse(

                            option.id(),

                            option.productId(),

                            option.name(),

                            option.sortOrder(),

                            option.values()

                                .stream()

                                .filter(value ->

                                    availableValueIds
                                        .contains(value.id())
                                )

                                .toList()
                        )
                    )

                    .filter(option ->

                        !option.values().isEmpty()
                    )

                    .toList();

        // ======================================
        // PRICE AND STOCK
        // ======================================

        BigDecimal minPrice =
                response.effectivePrice();

        BigDecimal maxPrice =
                response.effectivePrice();

        long totalStock =
                response.stockQuantity();

        if (response.hasVariants()) {

            minPrice = variants.stream()

                    .map(
                        ProductVariantResponse::effectivePrice
                    )

                    .min(BigDecimal::compareTo)

                    .orElse(null);

            maxPrice = variants.stream()

                    .map(
                        ProductVariantResponse::effectivePrice
                    )

                    .max(BigDecimal::compareTo)

                    .orElse(null);

            totalStock = variants.stream()

                    .mapToLong(
                        ProductVariantResponse::stockQuantity
                    )

                    .sum();
        }

        return new CustomGiftBoxProductResponse(

                response.id(),

                response.categoryId(),

                response.categoryName(),

                response.name(),

                response.slug(),

                response.shortDescription(),

                response.primaryImageUrl(),

                response.hasVariants(),

                minPrice,

                maxPrice,

                totalStock,

                response.preparationDays(),

                options,

                variants
        );
    }

    private boolean matchesPrice(

            BigDecimal price,

            CustomGiftBoxProductFilterRequest filter) {

        if (filter.minPrice() != null

                && price.compareTo(filter.minPrice()) < 0) {

            return false;
        }

        if (filter.maxPrice() != null

                && price.compareTo(filter.maxPrice()) > 0) {

            return false;
        }

        return true;
    }
}