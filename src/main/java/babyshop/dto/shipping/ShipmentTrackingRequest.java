package babyshop.dto.shipping;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ShipmentTrackingRequest(

        @NotBlank
        @Size(max = 150)
        @Pattern(regexp = "^[A-Za-z0-9_-]+$")
        String trackingNumber,

        @Size(max = 2048)
        String trackingUrl

) {
}