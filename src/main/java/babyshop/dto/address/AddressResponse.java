package babyshop.dto.address;

import java.time.Instant;

public record AddressResponse(

    Long id,

    String title,

    String firstName,

    String lastName,

    String phone,

    String countryCode,

    String city,

    String district,

    String neighborhood,

    String addressLine,

    String postalCode,

    boolean defaultShipping,

    boolean defaultBilling,

    Instant createdAt,

    Instant updatedAt

) {}