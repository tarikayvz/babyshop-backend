package babyshop.dto.variant;

public record VariantSelectedOptionResponse(

    Long optionId,
    String optionName,
    Long valueId,
    String value

) {}