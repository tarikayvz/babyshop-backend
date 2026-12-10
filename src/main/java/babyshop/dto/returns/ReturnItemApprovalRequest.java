package babyshop.dto.returns;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ReturnItemApprovalRequest(

        @NotNull
        @Positive
        Long returnItemId,

        @NotNull
        @Min(0)
        Integer approvedQuantity

) {
}