package babyshop.dto.payment;

import java.math.BigDecimal;
import java.time.Instant;

import babyshop.enums.PaymentAttemptStatus;
import babyshop.enums.PaymentProviderType;

public record AdminPaymentSummaryResponse(

        Long id,

        Long orderId,

        String orderNumber,

        Long customerId,

        String customerEmail,

        String paymentNumber,

        PaymentProviderType provider,

        PaymentAttemptStatus status,

        BigDecimal amount,

        BigDecimal refundedAmount,

        String currency,

        Instant paidAt,

        Instant createdAt,

        Instant updatedAt

) {
}