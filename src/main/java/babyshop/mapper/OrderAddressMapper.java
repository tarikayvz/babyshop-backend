package babyshop.mapper;

import org.springframework.stereotype.Component;

import babyshop.entity.Order;
import babyshop.entity.OrderAddress;
import babyshop.entity.UserAddress;

import babyshop.enums.OrderAddressType;

import babyshop.dto.order.OrderAddressResponse;

@Component
public class OrderAddressMapper {

    // ==========================================
    // CREATE ADDRESS SNAPSHOT
    // ==========================================

    public OrderAddress toSnapshot(

            Order order,

            UserAddress source,

            OrderAddressType addressType) {

        OrderAddress address = new OrderAddress();

        address.setOrder(order);

        address.setAddressType(addressType);

        address.setTitle(source.getTitle());

        address.setFirstName(source.getFirstName());

        address.setLastName(source.getLastName());

        address.setPhone(source.getPhone());

        address.setCountryCode(source.getCountryCode());

        address.setCity(source.getCity());

        address.setDistrict(source.getDistrict());

        address.setNeighborhood(source.getNeighborhood());

        address.setAddressLine(source.getAddressLine());

        address.setPostalCode(source.getPostalCode());

        return address;
    }

    // ==========================================
    // RESPONSE
    // ==========================================

    public OrderAddressResponse toResponse(
            OrderAddress address) {

        return new OrderAddressResponse(

            address.getId(),

            address.getAddressType(),

            address.getTitle(),

            address.getFirstName(),

            address.getLastName(),

            address.getPhone(),

            address.getCountryCode(),

            address.getCity(),

            address.getDistrict(),

            address.getNeighborhood(),

            address.getAddressLine(),

            address.getPostalCode()
        );
    }
}