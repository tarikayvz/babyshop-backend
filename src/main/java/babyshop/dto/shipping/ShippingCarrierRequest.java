package babyshop.dto.shipping;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ShippingCarrierRequest(

        @NotBlank
        @Size(max = 100)
        String name,

        @NotBlank
        @Size(max = 50)
        @Pattern(regexp = "^[A-Za-z0-9_-]+$")
        String code,

        @Size(max = 500)
        String description,

        @Size(max = 1000)
        String logoUrl,

        @Size(max = 1000)
        String websiteUrl,

        @Size(max = 1000)
        String trackingUrlTemplate,

        @NotNull
        @Min(0)
        Integer sortOrder

) {
}