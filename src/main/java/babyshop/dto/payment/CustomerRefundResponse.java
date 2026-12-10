package babyshop.dto.payment;

import java.math.BigDecimal;
import java.time.Instant;

import babyshop.enums.PaymentRefundStatus;

public record CustomerRefundResponse(

        Long id,

        Long paymentId,

        String refundNumber,

        BigDecimal amount,

        String currency,

        PaymentRefundStatus status,

        Instant completedAt,

        Instant createdAt

) {
}