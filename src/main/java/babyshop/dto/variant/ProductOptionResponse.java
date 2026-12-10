package babyshop.dto.variant;

import java.util.List;

public record ProductOptionResponse(

    Long id,
    Long productId,
    String name,
    int sortOrder,

    List<ProductOptionValueResponse> values

) {}