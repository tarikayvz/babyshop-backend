package babyshop.dto.shipping;

import java.math.BigDecimal;
import java.time.Instant;

public record ShippingMethodResponse(

        Long id,

        Long carrierId,

        String carrierName,

        String carrierCode,

        String carrierLogoUrl,

        String name,

        String code,

        String description,

        BigDecimal price,

        BigDecimal freeShippingThreshold,

        int minDeliveryDays,

        int maxDeliveryDays,

        String currency,

        boolean active,

        boolean carrierActive,

        boolean available,

        boolean defaultMethod,

        boolean alwaysFree,

        int sortOrder,

        Instant createdAt,

        Instant updatedAt

) {
}