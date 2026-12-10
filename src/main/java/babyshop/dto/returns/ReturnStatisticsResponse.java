package babyshop.dto.returns;

import java.math.BigDecimal;
import java.util.Map;

import babyshop.enums.ReturnStatus;
import babyshop.enums.ReturnType;

public record ReturnStatisticsResponse(

        long totalReturns,

        long activeReturns,

        long pendingApproval,

        long awaitingShipment,

        long awaitingInspection,

        long pendingRefunds,

        long pendingExchanges,

        long requiresReview,

        long completedReturns,

        long rejectedReturns,

        long cancelledReturns,

        BigDecimal totalRequestedRefundAmount,

        BigDecimal totalApprovedRefundAmount,

        BigDecimal totalRefundedAmount,

        BigDecimal pendingRefundAmount,

        Map<ReturnStatus, Long> statusDistribution,

        Map<ReturnType, Long> typeDistribution

) {
}