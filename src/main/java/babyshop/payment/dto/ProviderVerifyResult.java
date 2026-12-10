package babyshop.payment.dto;

import java.math.BigDecimal;
import java.time.Instant;

import babyshop.enums.ProviderPaymentStatus;

public record ProviderVerifyResult(

        ProviderPaymentStatus status,

        String paymentNumber,

        String providerPaymentId,

        BigDecimal paidAmount,

        String currency,

        Instant paidAt,

        String errorCode,

        String errorMessage

) {
}