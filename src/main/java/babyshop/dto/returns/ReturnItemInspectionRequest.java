package babyshop.dto.returns;

import babyshop.enums.ReturnItemCondition;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ReturnItemInspectionRequest(

        @NotNull
        @Positive
        Long returnItemId,

        @NotNull
        @Min(0)
        Integer receivedQuantity,

        @NotNull
        ReturnItemCondition itemCondition,

        @NotNull
        Boolean accepted,

        @Size(max = 1000)
        String inspectionNote

) {
}