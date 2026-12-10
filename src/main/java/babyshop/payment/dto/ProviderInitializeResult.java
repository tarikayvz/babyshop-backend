package babyshop.payment.dto;

import babyshop.enums.ProviderPaymentStatus;

public record ProviderInitializeResult(

        ProviderPaymentStatus status,

        String providerPaymentId,

        String providerSessionId,

        String checkoutUrl,

        String errorCode,

        String errorMessage

) {
}