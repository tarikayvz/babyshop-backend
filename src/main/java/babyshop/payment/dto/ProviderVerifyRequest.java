package babyshop.payment.dto;

public record ProviderVerifyRequest(

        String paymentNumber,

        String providerPaymentId,

        String providerSessionId

) {
}