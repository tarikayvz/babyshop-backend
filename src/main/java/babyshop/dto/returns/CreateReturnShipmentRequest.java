package babyshop.dto.returns;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateReturnShipmentRequest(

        @NotNull
        @Positive
        Long carrierId,

        @Size(max = 150)
        String returnShippingCode,

        @NotNull
        @DecimalMin("0.00")
        @Digits(integer = 12, fraction = 2)
        BigDecimal shippingFee

) {
}