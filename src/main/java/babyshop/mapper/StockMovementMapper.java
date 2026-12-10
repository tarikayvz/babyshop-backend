package babyshop.mapper;

import org.springframework.stereotype.Component;

import babyshop.dto.inventory.StockMovementResponse;

import babyshop.entity.StockMovement;
import babyshop.entity.ProductVariant;

@Component
public class StockMovementMapper {

    public StockMovementResponse toResponse(
            StockMovement movement) {

        ProductVariant variant = movement.getVariant();

        return new StockMovementResponse(

                movement.getId(),

                movement.getProduct().getId(),

                movement.getProduct().getName(),

                variant != null
                    ? variant.getId()
                    : null,

                variant != null
                    ? variant.getSku()
                    : movement.getProduct().getSku(),

                movement.getMovementType(),

                movement.getQuantityChange(),

                movement.getPreviousQuantity(),

                movement.getNewQuantity(),

                movement.getReason(),

                movement.getReferenceType(),

                movement.getReferenceId(),

                movement.getPerformedBy() != null
                    ? movement.getPerformedBy().getId()
                    : null,

                movement.getCreatedAt()
        );
    }
}