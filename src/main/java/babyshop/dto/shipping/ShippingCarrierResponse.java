package babyshop.dto.shipping;

import java.time.Instant;

public record ShippingCarrierResponse(

        Long id,

        String name,

        String code,

        String description,

        String logoUrl,

        String websiteUrl,

        String trackingUrlTemplate,

        boolean active,

        int sortOrder,

        Instant createdAt,

        Instant updatedAt

) {
}