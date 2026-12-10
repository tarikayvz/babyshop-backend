package babyshop.dto.customgiftbox;

import java.math.BigDecimal;

import jakarta.validation.constraints.*;

import babyshop.enums.ProductSort;

public record CustomGiftBoxProductFilterRequest(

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

    ProductSort sort,

    @PositiveOrZero
    Integer page,

    @Min(1)
    @Max(100)
    Integer size

) {

    public CustomGiftBoxProductFilterRequest {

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