package babyshop.dto.payment;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateRefundRequest(

        @NotNull(message = "Iade tutari zorunludur")
        @DecimalMin(
            value = "0.01",
            message = "Iade tutari en az 0.01 olmalidir"
        )
        @Digits(integer = 12, fraction = 2)
        BigDecimal amount,

        @NotBlank(message = "Iade nedeni zorunludur")
        @Size(max = 500)
        String reason

) {
}