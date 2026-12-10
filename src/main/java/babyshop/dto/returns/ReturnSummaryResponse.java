package babyshop.dto.returns;

import java.math.BigDecimal;
import java.time.Instant;

import babyshop.enums.ReturnReason;
import babyshop.enums.ReturnStatus;
import babyshop.enums.ReturnType;

public record ReturnSummaryResponse(

        Long id,
        String returnNumber,

        Long orderId,
        String orderNumber,

        ReturnType returnType,
        ReturnStatus status,
        ReturnReason reason,

        int itemCount,
        long totalQuantity,

        String primaryImageUrl,

        BigDecimal requestedRefundAmount,
        BigDecimal approvedRefundAmount,
        BigDecimal refundedAmount,

        String currency,

        boolean cancellable,

        Instant createdAt,
        Instant updatedAt

) {
}