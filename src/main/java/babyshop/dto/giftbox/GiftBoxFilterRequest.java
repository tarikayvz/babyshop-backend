package babyshop.dto.giftbox;

import java.math.BigDecimal;

import jakarta.validation.constraints.*;

import babyshop.enums.GiftBoxSort;

public record GiftBoxFilterRequest(

    @Size(max = 200)
    String search,

    @DecimalMin("0.00")
    @Digits(integer = 10, fraction = 2)
    BigDecimal minPrice,

    @DecimalMin("0.00")
    @Digits(integer = 10, fraction = 2)
    BigDecimal maxPrice,

    Boolean inStock,

    Boolean discounted,

    Boolean featured,

    GiftBoxSort sort,

    @PositiveOrZero
    Integer page,

    @Min(1)
    @Max(100)
    Integer size

) {

    public GiftBoxFilterRequest {

        if (sort == null) {

            sort = GiftBoxSort.NEWEST;
        }

        if (page == null) {

            page = 0;
        }

        if (size == null) {

            size = 20;
        }
    }
}