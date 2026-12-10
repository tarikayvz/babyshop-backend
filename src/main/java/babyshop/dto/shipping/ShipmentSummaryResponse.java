package babyshop.dto.shipping;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import babyshop.enums.ShipmentStatus;

public record ShipmentSummaryResponse(

        Long id,

        Long orderId,

        String orderNumber,

        String shipmentNumber,

        String carrierName,

        String carrierCode,

        String shippingMethodName,

        ShipmentStatus status,

        String trackingNumber,

        BigDecimal shippingFee,

        String currency,

        boolean freeShipping,

        LocalDate estimatedDeliveryDate,

        Instant shippedAt,

        Instant deliveredAt,

        Instant createdAt,

        Instant updatedAt

) {
}