package babyshop.dto.returns;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record RestockReturnItemRequest(

        @NotNull
        @Positive
        Integer quantity,

        @Size(max = 500)
        String reason

) {
}