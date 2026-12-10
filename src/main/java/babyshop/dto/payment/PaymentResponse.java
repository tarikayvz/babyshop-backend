package babyshop.dto.payment;

import java.math.BigDecimal;
import java.time.Instant;

import babyshop.enums.PaymentProviderType;
import babyshop.enums.PaymentAttemptStatus;

public record PaymentResponse(

        Long id,

        Long orderId,

        String orderNumber,

        String paymentNumber,

        PaymentProviderType provider,

        PaymentAttemptStatus status,

        BigDecimal amount,

        BigDecimal refundedAmount,

        BigDecimal netAmount,

        String currency,

        boolean expired,

        Instant expiresAt,

        Instant paidAt,

        Instant createdAt,

        Instant updatedAt

) {
}