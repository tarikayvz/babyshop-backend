package babyshop.dto.cart;

public record CartIssueResponse(

    String code,

    String message,

    Long cartItemId,

    Long productId,

    Long variantId,

    Long requiredQuantity,

    Long availableQuantity

) {}