package babyshop.payment.dto;

import java.math.BigDecimal;
import java.time.Instant;

import babyshop.enums.ProviderRefundStatus;

public record ProviderRefundResult(

        ProviderRefundStatus status,

        String refundNumber,

        String providerRefundId,

        BigDecimal refundedAmount,

        String currency,

        Instant completedAt,

        String errorCode,

        String errorMessage

) {
}