package babyshop.dto.inventory;

public record StockRequirement(

    Long productId,

    Long variantId,

    String productName,

    String sku,

    long requiredQuantity,

    int availableQuantity

) {

    public boolean sufficient() {

        return requiredQuantity <= availableQuantity;
    }

    public long missingQuantity() {

        return Math.max(

            0L,

            requiredQuantity - availableQuantity
        );
    }
}