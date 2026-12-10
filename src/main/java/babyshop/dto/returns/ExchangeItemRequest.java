package babyshop.dto.returns;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ExchangeItemRequest(

        @NotNull
        @Positive
        Long returnItemId,

        @Positive
        Long replacementVariantId

) {
}