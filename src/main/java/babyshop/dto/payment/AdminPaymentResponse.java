package babyshop.dto.payment;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import babyshop.enums.PaymentProviderType;
import babyshop.enums.PaymentAttemptStatus;

public record AdminPaymentResponse(

        Long id,

        Long orderId,

        String orderNumber,

        Long customerId,

        String customerEmail,

        String paymentNumber,

        PaymentProviderType provider,

        String providerPaymentId,

        PaymentAttemptStatus status,

        BigDecimal amount,

        BigDecimal refundedAmount,

        BigDecimal pendingRefundAmount,

        BigDecimal refundableAmount,

        BigDecimal netAmount,

        String currency,

        String failureCode,

        String failureMessage,

        boolean expired,

        boolean refundable,

        List<PaymentTransactionResponse> transactions,

        List<PaymentRefundResponse> refunds,

        Instant expiresAt,

        Instant paidAt,

        Instant createdAt,

        Instant updatedAt

) {
}