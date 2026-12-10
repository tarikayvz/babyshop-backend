package babyshop.dto.order;

import babyshop.enums.OrderAddressType;

public record OrderAddressResponse(

    Long id,

    OrderAddressType addressType,

    String title,

    String firstName,

    String lastName,

    String phone,

    String countryCode,

    String city,

    String district,

    String neighborhood,

    String addressLine,

    String postalCode

) {
}