package babyshop.dto.order;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateOrderRequest(

        @NotNull
        @Positive
        Long shippingAddressId,

        @NotNull
        @Positive
        Long billingAddressId,

        @Size(max = 1000)
        String customerNote,

        @Positive
        Long shippingMethodId

) {
}