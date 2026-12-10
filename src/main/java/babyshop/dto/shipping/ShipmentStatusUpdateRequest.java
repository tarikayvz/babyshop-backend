package babyshop.dto.shipping;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import babyshop.enums.ShipmentStatus;

public record ShipmentStatusUpdateRequest(

        @NotNull
        ShipmentStatus status,

        @Size(max = 500)
        String description,

        @Size(max = 255)
        String location

) {
}