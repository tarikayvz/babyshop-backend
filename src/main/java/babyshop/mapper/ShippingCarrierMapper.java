package babyshop.mapper;

import org.springframework.stereotype.Component;

import babyshop.entity.ShippingCarrier;
import babyshop.dto.shipping.ShippingCarrierResponse;

@Component
public class ShippingCarrierMapper {

    public ShippingCarrierResponse toResponse(
            ShippingCarrier carrier
    ) {

        return new ShippingCarrierResponse(

            carrier.getId(),

            carrier.getName(),

            carrier.getCode(),

            carrier.getDescription(),

            carrier.getLogoUrl(),

            carrier.getWebsiteUrl(),

            carrier.getTrackingUrlTemplate(),

            carrier.isActive(),

            carrier.getSortOrder(),

            carrier.getCreatedAt(),

            carrier.getUpdatedAt()
        );
    }
}