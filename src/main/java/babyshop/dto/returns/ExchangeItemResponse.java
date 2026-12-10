package babyshop.dto.returns;

public record ExchangeItemResponse(

        Long id,

        Long returnItemId,

        Long productId,

        Long variantId,

        String productName,

        String sku,

        int quantity

) {
}