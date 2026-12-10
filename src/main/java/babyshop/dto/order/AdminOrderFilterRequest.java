package babyshop.dto.order;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import babyshop.enums.OrderStatus;
import babyshop.enums.PaymentStatus;
import babyshop.enums.OrderStockStatus;

public record AdminOrderFilterRequest(

    @Size(max = 255)
    String search,

    @Positive
    Long userId,

    OrderStatus status,

    PaymentStatus paymentStatus,

    OrderStockStatus stockStatus,

    LocalDate startDate,

    LocalDate endDate,

    @DecimalMin("0.00")
    BigDecimal minTotal,

    @DecimalMin("0.00")
    BigDecimal maxTotal,

    @Min(0)
    Integer page,

    @Min(1)
    @Max(100)
    Integer size

) {

    public AdminOrderFilterRequest {

        page = page == null ? 0 : page;

        size = size == null ? 20 : size;
    }
}