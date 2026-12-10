package babyshop.mapper;

import java.util.List;

import org.springframework.stereotype.Component;

import babyshop.dto.variant.ProductOptionResponse;
import babyshop.dto.variant.ProductOptionValueResponse;

import babyshop.entity.ProductOption;
import babyshop.entity.ProductOptionValue;

@Component
public class ProductOptionMapper {

    public ProductOptionValueResponse toValueResponse(
            ProductOptionValue value) {

        return new ProductOptionValueResponse(

                value.getId(),
                value.getOption().getId(),
                value.getValue(),
                value.getSortOrder()
        );
    }

    public ProductOptionResponse toResponse(
            ProductOption option,
            List<ProductOptionValue> values) {

        return new ProductOptionResponse(

                option.getId(),
                option.getProduct().getId(),
                option.getName(),
                option.getSortOrder(),

                values.stream()
                    .map(this::toValueResponse)
                    .toList()
        );
    }
}