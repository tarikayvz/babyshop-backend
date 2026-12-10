package babyshop.payment.dto;

import babyshop.dto.payment.InitializePaymentResponse;

import babyshop.enums.PaymentProviderType;

public record PaymentInitializationContext(

        Long paymentId,

        Long orderId,

        Long transactionId,

        PaymentProviderType provider,

        boolean providerCallRequired,

        ProviderInitializeRequest providerRequest,

        InitializePaymentResponse existingResponse

) {
}