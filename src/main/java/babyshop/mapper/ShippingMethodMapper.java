package babyshop.mapper;

import org.springframework.stereotype.Component;

import babyshop.entity.ShippingMethod;
import babyshop.entity.ShippingCarrier;

import babyshop.dto.shipping.ShippingMethodResponse;

@Component
public class ShippingMethodMapper {

    public ShippingMethodResponse toResponse(
            ShippingMethod method
    ) {

        ShippingCarrier carrier =
                method.getCarrier();

        return new ShippingMethodResponse(

            method.getId(),

            carrier.getId(),

            carrier.getName(),

            carrier.getCode(),

            carrier.getLogoUrl(),

            method.getName(),

            method.getCode(),

            method.getDescription(),

            method.getPrice(),

            method.getFreeShippingThreshold(),

            method.getMinDeliveryDays(),

            method.getMaxDeliveryDays(),

            method.getCurrency(),

            method.isActive(),

            carrier.isActive(),

            method.isAvailable(),

            method.isDefaultMethod(),

            method.isAlwaysFree(),

            method.getSortOrder(),

            method.getCreatedAt(),

            method.getUpdatedAt()
        );
    }
}