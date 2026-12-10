package babyshop.payment.dto;

import babyshop.enums.PaymentProviderType;

public record PaymentVerificationContext(

        Long paymentId,

        Long orderId,

        Long transactionId,

        PaymentProviderType provider,

        ProviderVerifyRequest providerRequest

) {
}