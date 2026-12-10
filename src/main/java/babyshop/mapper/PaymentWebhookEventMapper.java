package babyshop.mapper;

import org.springframework.stereotype.Component;

import babyshop.entity.PaymentWebhookEvent;

import babyshop.dto.payment.PaymentWebhookEventResponse;

@Component
public class PaymentWebhookEventMapper {

    public PaymentWebhookEventResponse toResponse(
            PaymentWebhookEvent event
    ) {

        Long paymentId = event.getPayment() != null

                ? event.getPayment().getId()

                : null;

        return new PaymentWebhookEventResponse(

                event.getId(),

                paymentId,

                event.getProvider(),

                event.getProviderEventId(),

                event.getEventType(),

                event.getPayloadHash(),

                event.getStatus(),

                event.isSignatureVerified(),

                event.getAttemptCount(),

                event.getErrorMessage(),

                event.getReceivedAt(),

                event.getProcessedAt(),

                event.getUpdatedAt()
        );
    }
}