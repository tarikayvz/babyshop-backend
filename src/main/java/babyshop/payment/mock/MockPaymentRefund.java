package babyshop.payment.mock;

import java.math.BigDecimal;
import java.time.Instant;

public record MockPaymentRefund(

        String refundNumber,

        String paymentNumber,

        String providerRefundId,

        BigDecimal amount,

        String currency,

        String reason,

        Instant completedAt

) {
}