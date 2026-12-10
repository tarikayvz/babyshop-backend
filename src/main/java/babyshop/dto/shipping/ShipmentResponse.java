package babyshop.dto.shipping;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import babyshop.enums.ShipmentStatus;

public record ShipmentResponse(

        Long id,

        Long orderId,

        String orderNumber,

        Long shippingMethodId,

        String shipmentNumber,

        String carrierName,

        String carrierCode,

        String shippingMethodName,

        String shippingMethodCode,

        BigDecimal shippingFee,

        String currency,

        boolean freeShipping,

        int minDeliveryDays,

        int maxDeliveryDays,

        LocalDate estimatedDeliveryDate,

        ShipmentStatus status,

        String trackingNumber,

        String trackingUrl,

        boolean hasTrackingNumber,

        boolean shipped,

        boolean delivered,

        boolean terminal,

        boolean cancellable,

        Instant shippedAt,

        Instant deliveredAt,

        Instant returnedAt,

        Instant cancelledAt,

        String cancellationReason,

        List<ShipmentHistoryResponse> statusHistory,

        Instant createdAt,

        Instant updatedAt

) {
}