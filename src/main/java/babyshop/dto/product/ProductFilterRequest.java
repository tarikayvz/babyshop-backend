package babyshop.dto.product;

import java.math.BigDecimal;

import babyshop.enums.ProductSort;

import jakarta.validation.constraints.*;

public record ProductFilterRequest(

    @Size(max = 200)
    String search,

    @Positive
    Long categoryId,

    @DecimalMin("0.00")
    @Digits(integer = 10, fraction = 2)
    BigDecimal minPrice,

    @DecimalMin("0.00")
    @Digits(integer = 10, fraction = 2)
    BigDecimal maxPrice,

    Boolean inStock,

    Boolean discounted,

    Boolean featured,

    Boolean giftBoxEligible,

    Boolean handmade,

    ProductSort sort,

    @PositiveOrZero
    Integer page,

    @Min(1)
    @Max(100)
    Integer size

) {

    public ProductFilterRequest {

        if (sort == null) {
            sort = ProductSort.NEWEST;
        }

        if (page == null) {
            page = 0;
        }

        if (size == null) {
            size = 20;
        }
    }
}