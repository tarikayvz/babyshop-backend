package babyshop.dto.payment;

import java.time.Instant;

import babyshop.enums.PaymentProviderType;
import babyshop.enums.PaymentWebhookStatus;

public record PaymentWebhookEventResponse(

        Long id,

        Long paymentId,

        PaymentProviderType provider,

        String providerEventId,

        String eventType,

        String payloadHash,

        PaymentWebhookStatus status,

        boolean signatureVerified,

        int attemptCount,

        String errorMessage,

        Instant receivedAt,

        Instant processedAt,

        Instant updatedAt

) {
}