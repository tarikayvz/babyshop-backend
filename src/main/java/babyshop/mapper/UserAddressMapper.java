package babyshop.mapper;

import org.springframework.stereotype.Component;

import babyshop.dto.address.AddressResponse;
import babyshop.entity.UserAddress;

@Component
public class UserAddressMapper {

    public AddressResponse toResponse(UserAddress address) {

        return new AddressResponse(

            address.getId(),

            address.getTitle(),

            address.getFirstName(),

            address.getLastName(),

            address.getPhone(),

            address.getCountryCode(),

            address.getCity(),

            address.getDistrict(),

            address.getNeighborhood(),

            address.getAddressLine(),

            address.getPostalCode(),

            address.isDefaultShipping(),

            address.isDefaultBilling(),

            address.getCreatedAt(),

            address.getUpdatedAt()
        );
    }
}