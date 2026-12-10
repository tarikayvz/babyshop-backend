package babyshop.dto.returns;

import babyshop.enums.ReturnShipmentStatus;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReturnShipmentStatusRequest(

        @NotNull
        ReturnShipmentStatus status,

        @Size(max = 1000)
        String description

) {
}