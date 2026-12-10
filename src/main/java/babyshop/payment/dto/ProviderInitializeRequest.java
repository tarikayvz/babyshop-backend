package babyshop.payment.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record ProviderInitializeRequest(

        String paymentNumber,

        String orderNumber,

        BigDecimal amount,

        String currency,

        String customerEmail,

        String callbackUrl,

        Instant expiresAt

) {
}