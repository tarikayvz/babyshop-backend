package babyshop.payment.mock;

import java.math.BigDecimal;
import java.time.Instant;

import babyshop.enums.ProviderPaymentStatus;

public record MockPaymentSession(

        String paymentNumber,

        String providerPaymentId,

        String sessionId,

        BigDecimal amount,

        String currency,

        ProviderPaymentStatus status,

        BigDecimal refundedAmount,

        Instant expiresAt,

        Instant paidAt

) {

    public boolean isPending() {

        return status == ProviderPaymentStatus.PENDING;
    }

    public boolean isSucceeded() {

        return status == ProviderPaymentStatus.SUCCEEDED;
    }

    public boolean isExpired() {

        return expiresAt != null
                && !Instant.now().isBefore(expiresAt);
    }

    public BigDecimal getRemainingRefundableAmount() {

        return amount.subtract(refundedAmount);
    }
}