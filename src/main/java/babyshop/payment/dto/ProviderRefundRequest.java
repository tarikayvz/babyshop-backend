package babyshop.payment.dto;

import java.math.BigDecimal;

public record ProviderRefundRequest(

        String refundNumber,

        String paymentNumber,

        String providerPaymentId,

        BigDecimal amount,

        String currency,

        String reason

) {
}