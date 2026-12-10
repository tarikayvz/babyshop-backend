package babyshop.mapper;

import java.util.List;

import org.springframework.stereotype.Component;

import babyshop.entity.Shipment;
import babyshop.entity.ShipmentHistory;

import babyshop.dto.shipping.ShipmentResponse;
import babyshop.dto.shipping.ShipmentSummaryResponse;
import babyshop.dto.shipping.ShipmentHistoryResponse;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class ShipmentMapper {

    private final ShipmentHistoryMapper historyMapper;

    // ==========================================
    // DETAILED RESPONSE
    // ==========================================

    public ShipmentResponse toResponse(

            Shipment shipment,

            List<ShipmentHistory> histories

    ) {

        List<ShipmentHistoryResponse> statusHistory =
                histories.stream()

                    .map(historyMapper::toResponse)

                    .toList();

        return new ShipmentResponse(

            shipment.getId(),

            shipment.getOrder().getId(),

            shipment.getOrder().getOrderNumber(),

            shipment.getShippingMethod().getId(),

            shipment.getShipmentNumber(),

            shipment.getCarrierName(),

            shipment.getCarrierCode(),

            shipment.getShippingMethodName(),

            shipment.getShippingMethodCode(),

            shipment.getShippingFee(),

            shipment.getCurrency(),

            shipment.isFreeShipping(),

            shipment.getMinDeliveryDays(),

            shipment.getMaxDeliveryDays(),

            shipment.getEstimatedDeliveryDate(),

            shipment.getStatus(),

            shipment.getTrackingNumber(),

            shipment.getTrackingUrl(),

            shipment.hasTrackingNumber(),

            shipment.hasBeenShipped(),

            shipment.isDelivered(),

            shipment.isTerminal(),

            shipment.isCancellable(),

            shipment.getShippedAt(),

            shipment.getDeliveredAt(),

            shipment.getReturnedAt(),

            shipment.getCancelledAt(),

            shipment.getCancellationReason(),

            statusHistory,

            shipment.getCreatedAt(),

            shipment.getUpdatedAt()
        );
    }

    // ==========================================
    // SUMMARY RESPONSE
    // ==========================================

    public ShipmentSummaryResponse toSummaryResponse(
            Shipment shipment
    ) {

        return new ShipmentSummaryResponse(

            shipment.getId(),

            shipment.getOrder().getId(),

            shipment.getOrder().getOrderNumber(),

            shipment.getShipmentNumber(),

            shipment.getCarrierName(),

            shipment.getCarrierCode(),

            shipment.getShippingMethodName(),

            shipment.getStatus(),

            shipment.getTrackingNumber(),

            shipment.getShippingFee(),

            shipment.getCurrency(),

            shipment.isFreeShipping(),

            shipment.getEstimatedDeliveryDate(),

            shipment.getShippedAt(),

            shipment.getDeliveredAt(),

            shipment.getCreatedAt(),

            shipment.getUpdatedAt()
        );
    }
}