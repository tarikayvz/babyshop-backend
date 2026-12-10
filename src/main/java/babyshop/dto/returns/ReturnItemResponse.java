package babyshop.dto.returns;

import java.math.BigDecimal;
import java.time.Instant;

import babyshop.enums.ReturnItemCondition;
import babyshop.enums.ReturnItemStatus;
import babyshop.enums.ReturnReason;

public record ReturnItemResponse(

        Long id,
        Long orderItemId,

        String productName,
        String sku,
        String imageUrl,

        int orderedQuantity,
        int quantity,
        int approvedQuantity,
        int receivedQuantity,
        int restockedQuantity,

        int remainingReceiveQuantity,
        int remainingRestockQuantity,

        ReturnItemStatus status,
        ReturnItemCondition itemCondition,
        ReturnReason reason,

        String customerNote,

        BigDecimal unitRefundAmount,
        BigDecimal requestedRefundAmount,
        BigDecimal approvedRefundAmount,

        boolean inspected,
        boolean fullyReceived,
        boolean restockable,

        Instant inspectedAt,
        Instant createdAt,
        Instant updatedAt

) {
}