package babyshop.dto.returns;

import babyshop.enums.ReturnReason;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ReturnItemRequest(

        @NotNull
        @Positive
        Long orderItemId,

        @NotNull
        @Positive
        Integer quantity,

        @NotNull
        ReturnReason reason,

        @Size(max = 1000)
        String customerNote

) {
}