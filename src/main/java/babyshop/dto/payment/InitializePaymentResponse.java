package babyshop.dto.payment;

import java.math.BigDecimal;
import java.time.Instant;

import babyshop.enums.PaymentProviderType;
import babyshop.enums.PaymentAttemptStatus;

public record InitializePaymentResponse(

        Long paymentId,

        Long orderId,

        String paymentNumber,

        PaymentProviderType provider,

        PaymentAttemptStatus status,

        BigDecimal amount,

        String currency,

        String checkoutUrl,

        Instant expiresAt

) {
}