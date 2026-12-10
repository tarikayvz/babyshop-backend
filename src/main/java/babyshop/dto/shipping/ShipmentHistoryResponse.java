package babyshop.dto.shipping;

import java.time.Instant;

import babyshop.enums.ShipmentStatus;
import babyshop.enums.ShipmentHistorySource;

public record ShipmentHistoryResponse(

        Long id,

        Long shipmentId,

        ShipmentStatus previousStatus,

        ShipmentStatus newStatus,

        String description,

        String location,

        ShipmentHistorySource source,

        Instant createdAt

) {
}