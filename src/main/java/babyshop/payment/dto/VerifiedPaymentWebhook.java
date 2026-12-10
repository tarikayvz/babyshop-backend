package babyshop.payment.dto;

import babyshop.enums.PaymentProviderType;

public record VerifiedPaymentWebhook(

        PaymentProviderType provider,

        String providerEventId,

        String eventType,

        String paymentNumber,

        String payloadHash

) {
}