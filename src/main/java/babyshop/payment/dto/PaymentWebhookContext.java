package babyshop.payment.dto;

public record PaymentWebhookContext(

        Long eventId,

        Long paymentId,

        boolean processingRequired

) {
}