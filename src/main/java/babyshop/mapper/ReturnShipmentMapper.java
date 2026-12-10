package babyshop.mapper;

import org.springframework.stereotype.Component;

import babyshop.dto.returns.ReturnShipmentResponse;
import babyshop.entity.ReturnShipment;

@Component
public class ReturnShipmentMapper {

    public ReturnShipmentResponse toResponse(
            ReturnShipment shipment) {

        if (shipment == null) {
            return null;
        }

        Long carrierId = shipment.getCarrier() != null
                ? shipment.getCarrier().getId()
                : null;

        return new ReturnShipmentResponse(

                shipment.getId(),
                shipment.getReturnRequest().getId(),
                carrierId,

                shipment.getCarrierName(),
                shipment.getCarrierCode(),

                shipment.getTrackingNumber(),
                shipment.getTrackingUrl(),
                shipment.getReturnShippingCode(),

                shipment.getShippingFee(),
                shipment.getCurrency(),

                shipment.getStatus(),

                shipment.hasTrackingNumber(),
                shipment.hasReturnShippingCode(),
                shipment.hasBeenShipped(),
                shipment.isDelivered(),
                shipment.isFreeShipping(),
                shipment.isCancellable(),

                shipment.getShippedAt(),
                shipment.getDeliveredAt(),
                shipment.getCancelledAt(),

                shipment.getCreatedAt(),
                shipment.getUpdatedAt()
        );
    }
}