package babyshop.dto.returns;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import babyshop.enums.ReturnReason;
import babyshop.enums.ReturnStatus;
import babyshop.enums.ReturnType;

public record ReturnResponse(

        Long id,
        String returnNumber,

        Long orderId,
        String orderNumber,

        ReturnType returnType,
        ReturnStatus status,
        ReturnReason reason,

        String customerNote,
        String rejectionReason,
        String cancellationReason,

        BigDecimal requestedRefundAmount,
        BigDecimal approvedRefundAmount,
        BigDecimal refundedAmount,
        BigDecimal remainingRefundAmount,

        String currency,

        int itemCount,
        long totalQuantity,
        long totalApprovedQuantity,
        long totalReceivedQuantity,
        long totalRestockedQuantity,

        boolean cancellable,
        boolean terminal,
        boolean fullyRefunded,

        List<ReturnItemResponse> items,

        ReturnShipmentResponse shipment,

        List<ReturnHistoryResponse> statusHistory,

        Instant reviewedAt,
        Instant approvedAt,
        Instant rejectedAt,
        Instant receivedAt,
        Instant completedAt,
        Instant cancelledAt,

        Instant createdAt,
        Instant updatedAt

) {
}