package babyshop.dto.returns;

import java.math.BigDecimal;
import java.time.Instant;

import babyshop.enums.ReturnShipmentStatus;

public record ReturnShipmentResponse(

        Long id,
        Long returnRequestId,
        Long carrierId,

        String carrierName,
        String carrierCode,

        String trackingNumber,
        String trackingUrl,
        String returnShippingCode,

        BigDecimal shippingFee,
        String currency,

        ReturnShipmentStatus status,

        boolean hasTrackingNumber,
        boolean hasReturnShippingCode,
        boolean shipped,
        boolean delivered,
        boolean freeShipping,
        boolean cancellable,

        Instant shippedAt,
        Instant deliveredAt,
        Instant cancelledAt,

        Instant createdAt,
        Instant updatedAt

) {
}