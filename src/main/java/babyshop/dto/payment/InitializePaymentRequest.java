package babyshop.dto.payment;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record InitializePaymentRequest(

        @NotNull(message = "Siparis ID zorunludur")
        @Positive(message = "Siparis ID pozitif olmalidir")
        Long orderId

) {
}