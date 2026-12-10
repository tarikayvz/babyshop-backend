package babyshop.dto.returns;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record InspectReturnRequest(

        @NotEmpty
        @Size(max = 100)
        List<@NotNull @Valid ReturnItemInspectionRequest> items,

        @Size(max = 1000)
        String adminNote

) {
}