package babyshop.dto.returns;

import java.util.List;

import babyshop.enums.ReturnReason;
import babyshop.enums.ReturnType;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateReturnRequest(

        @NotNull
        @Positive
        Long orderId,

        @NotNull
        ReturnType returnType,

        @NotNull
        ReturnReason reason,

        @Size(max = 1000)
        String customerNote,

        @NotEmpty
        @Size(max = 100)
        List<@NotNull @Valid ReturnItemRequest> items

) {
}