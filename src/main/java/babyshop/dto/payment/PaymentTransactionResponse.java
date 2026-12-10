package babyshop.dto.payment;

import java.math.BigDecimal;
import java.time.Instant;

import babyshop.enums.PaymentTransactionType;
import babyshop.enums.PaymentTransactionStatus;

public record PaymentTransactionResponse(

        Long id,

        Long paymentId,

        PaymentTransactionType transactionType,

        PaymentTransactionStatus status,

        BigDecimal amount,

        String currency,

        String providerTransactionId,

        String errorCode,

        String errorMessage,

        String description,

        Instant createdAt,

        Instant updatedAt

) {
}