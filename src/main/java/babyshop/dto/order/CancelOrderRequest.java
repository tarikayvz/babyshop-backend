package babyshop.dto.order;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CancelOrderRequest(

    @NotBlank(message = "Iptal nedeni zorunludur")
    @Size(max = 500)
    String reason

) {
}