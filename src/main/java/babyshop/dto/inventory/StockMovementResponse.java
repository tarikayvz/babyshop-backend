package babyshop.dto.inventory;

import java.time.Instant;

import babyshop.enums.StockMovementType;
import babyshop.enums.StockReferenceType;

public record StockMovementResponse(

    Long id,

    Long productId,
    String productName,

    Long variantId,

    String sku,

    StockMovementType movementType,

    int quantityChange,
    int previousQuantity,
    int newQuantity,

    String reason,

    StockReferenceType referenceType,
    Long referenceId,

    Long performedBy,

    Instant createdAt

) {}