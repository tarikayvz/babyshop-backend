package babyshop.dto.inventory;

public record StockResponse(

    Long productId,

    String productName,

    Long variantId,

    String sku,

    long stockQuantity,

    boolean inStock,

    boolean hasVariants

) {}