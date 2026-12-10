package babyshop.dto.order;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import babyshop.enums.OrderStatus;

public record UpdateOrderStatusRequest(

    @NotNull(message = "Siparis durumu zorunludur")
    OrderStatus status,

    @Size(max = 500)
    String reason

) {
}