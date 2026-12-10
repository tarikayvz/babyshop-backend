package babyshop.dto.payment;

import java.math.BigDecimal;
import java.time.Instant;

import babyshop.enums.PaymentRefundStatus;

public record PaymentRefundResponse(

        Long id,

        Long paymentId,

        Long requestedBy,

        String refundNumber,

        String providerRefundId,

        BigDecimal amount,

        String currency,

        PaymentRefundStatus status,

        String reason,

        String failureCode,

        String failureMessage,

        Instant completedAt,

        Instant createdAt,

        Instant updatedAt

) {
}