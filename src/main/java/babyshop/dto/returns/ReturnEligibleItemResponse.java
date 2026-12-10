package babyshop.dto.returns;

import java.math.BigDecimal;

public record ReturnEligibleItemResponse(

        Long orderItemId,

        String productName,
        String sku,
        String imageUrl,

        int orderedQuantity,

        long pendingReturnQuantity,
        long approvedReturnQuantity,
        long availableReturnQuantity,

        BigDecimal unitRefundAmount,
        BigDecimal maximumRefundAmount,

        boolean eligible,

        String ineligibilityReason

) {
}