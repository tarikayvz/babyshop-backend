package babyshop.dto.order;

public record OrderStockRequirement(

    Long productId,

    Long variantId,

    long quantity

) {
}