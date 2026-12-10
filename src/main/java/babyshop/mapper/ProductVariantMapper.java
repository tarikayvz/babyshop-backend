package babyshop.mapper;

import java.math.BigDecimal;
import java.math.RoundingMode;

import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Component;

import babyshop.dto.variant.ProductVariantResponse;
import babyshop.dto.variant.VariantSelectedOptionResponse;

import babyshop.entity.ProductVariant;
import babyshop.entity.ProductOptionValue;

@Component
public class ProductVariantMapper {

    public ProductVariantResponse toResponse(
            ProductVariant variant) {

        List<VariantSelectedOptionResponse> selectedOptions =
                variant.getOptionValues()
                    .stream()
                    .sorted(
                        Comparator
                            .comparingInt(
                                (ProductOptionValue value) ->
                                    value.getOption()
                                        .getSortOrder()
                            )
                            .thenComparing(
                                value -> value.getOption()
                                    .getId()
                            )
                    )
                    .map(value ->
                        new VariantSelectedOptionResponse(

                            value.getOption().getId(),
                            value.getOption().getName(),
                            value.getId(),
                            value.getValue()
                        )
                    )
                    .toList();

        return new ProductVariantResponse(

                variant.getId(),
                variant.getProduct().getId(),
                variant.getSku(),

                variant.getPrice(),
                variant.getSalePrice(),
                variant.getEffectivePrice(),

                calculateDiscount(variant),
                variant.getStockQuantity(),

                variant.isInStock(),
                variant.isActive(),

                selectedOptions,

                variant.getCreatedAt(),
                variant.getUpdatedAt()
        );
    }

    private int calculateDiscount(
            ProductVariant variant) {

        if (variant.getSalePrice() == null) {

            return 0;
        }

        return variant.getPrice()
                .subtract(variant.getSalePrice())
                .multiply(BigDecimal.valueOf(100))
                .divide(
                        variant.getPrice(),
                        0,
                        RoundingMode.DOWN
                )
                .intValue();
    }
}