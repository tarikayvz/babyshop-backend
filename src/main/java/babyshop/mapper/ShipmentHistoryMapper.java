package babyshop.mapper;

import org.springframework.stereotype.Component;

import babyshop.entity.ShipmentHistory;

import babyshop.dto.shipping.ShipmentHistoryResponse;

@Component
public class ShipmentHistoryMapper {

    public ShipmentHistoryResponse toResponse(
            ShipmentHistory history
    ) {

        return new ShipmentHistoryResponse(

            history.getId(),

            history.getShipment().getId(),

            history.getPreviousStatus(),

            history.getNewStatus(),

            history.getDescription(),

            history.getLocation(),

            history.getSource(),

            history.getCreatedAt()
        );
    }
}