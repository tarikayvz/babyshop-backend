package babyshop.dto.variant;

public record ProductOptionValueResponse(

    Long id,
    Long optionId,
    String value,
    int sortOrder

) {}