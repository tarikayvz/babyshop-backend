package babyshop.dto.inventory;

public record LowStockResponse(

    Long productId,

    String productName,

    Long variantId,

    String sku,

    int stockQuantity

) {}