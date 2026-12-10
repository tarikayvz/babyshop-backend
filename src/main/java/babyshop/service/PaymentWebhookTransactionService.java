package babyshop.service;

import java.time.Instant;
import java.util.Objects;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;

import babyshop.entity.Payment;
import babyshop.entity.PaymentWebhookEvent;

import babyshop.enums.PaymentWebhookStatus;

import babyshop.exception.ApiException;

import babyshop.repository.OrderRepository;
import babyshop.repository.PaymentRepository;
import babyshop.repository.PaymentWebhookEventRepository;

import babyshop.payment.dto.VerifiedPaymentWebhook;
import babyshop.payment.dto.PaymentWebhookContext;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PaymentWebhookTransactionService {

    private final PaymentRepository paymentRepository;

    private final OrderRepository orderRepository;

    private final PaymentWebhookEventRepository
            webhookRepository;

    // ==========================================
    // REGISTER WEBHOOK
    // ==========================================

    @Transactional
    public PaymentWebhookContext registerEvent(
            VerifiedPaymentWebhook webhook
    ) {

        validateWebhook(webhook);

        Payment payment = paymentRepository

                .findByPaymentNumber(
                    webhook.paymentNumber()
                )

                .orElseThrow(() -> new ApiException(

                    HttpStatus.NOT_FOUND,

                    "PAYMENT_NOT_FOUND",

                    "Odeme bulunamadi"
                ));

        if (payment.getProvider()
                != webhook.provider()) {

            throw new ApiException(

                HttpStatus.BAD_REQUEST,

                "WEBHOOK_PROVIDER_MISMATCH",

                "Odeme saglayicisi uyusmuyor"
            );
        }

        orderRepository

                .findByIdForUpdate(
                    payment.getOrder().getId()
                )

                .orElseThrow(() ->
                    new IllegalStateException(
                        "Order not found"
                    )
                );

        PaymentWebhookEvent existing =
                webhookRepository

                    .findByProviderAndProviderEventId(

                        webhook.provider(),

                        webhook.providerEventId()
                    )

                    .orElse(null);

        if (existing != null) {

            existing = lockEvent(existing.getId());

            validateExistingEvent(

                existing,

                payment,

                webhook
            );

            if (existing.isTerminal()

                    || existing.getStatus()
                        == PaymentWebhookStatus.PROCESSING) {

                return new PaymentWebhookContext(

                    existing.getId(),

                    payment.getId(),

                    false
                );
            }

            existing.setStatus(
                PaymentWebhookStatus.PROCESSING
            );

            existing.setAttemptCount(
                existing.getAttemptCount() + 1
            );

            existing.setErrorMessage(null);

            webhookRepository.save(existing);

            return new PaymentWebhookContext(

                existing.getId(),

                payment.getId(),

                true
            );
        }

        PaymentWebhookEvent event =
                new PaymentWebhookEvent();

        event.setPayment(payment);

        event.setProvider(webhook.provider());

        event.setProviderEventId(
                webhook.providerEventId()
        );

        event.setEventType(webhook.eventType());

        event.setPayloadHash(webhook.payloadHash());

        event.setSignatureVerified(true);

        event.setAttemptCount(1);

        event.setStatus(
                PaymentWebhookStatus.PROCESSING
        );

        PaymentWebhookEvent saved =
                webhookRepository.saveAndFlush(event);

        return new PaymentWebhookContext(

                saved.getId(),

                payment.getId(),

                true
        );
    }

    // ==========================================
    // MARK PROCESSED
    // ==========================================

    @Transactional
    public void markProcessed(Long eventId) {

        PaymentWebhookEvent event =
                lockEvent(eventId);

        if (event.isTerminal()) {

            return;
        }

        event.setStatus(
                PaymentWebhookStatus.PROCESSED
        );

        event.setProcessedAt(Instant.now());

        event.setErrorMessage(null);

        webhookRepository.save(event);
    }

    // ==========================================
    // MARK FAILED
    // ==========================================

    @Transactional
    public void markFailed(Long eventId) {

        PaymentWebhookEvent event =
                lockEvent(eventId);

        if (event.isTerminal()) {

            return;
        }

        event.setStatus(
                PaymentWebhookStatus.FAILED
        );

        event.setErrorMessage(
                "Odeme bildirimi tamamlanamadi"
        );

        webhookRepository.save(event);
    }

    // ==========================================
    // VALIDATION
    // ==========================================

    private void validateWebhook(
            VerifiedPaymentWebhook webhook
    ) {

        if (webhook == null

                || webhook.provider() == null

                || !validText(
                    webhook.providerEventId(), 255)

                || !validText(
                    webhook.eventType(), 100)

                || !validText(
                    webhook.paymentNumber(), 100)

                || webhook.payloadHash() == null

                || !webhook.payloadHash().matches(
                    "[a-fA-F0-9]{64}")) {

            throw new ApiException(

                HttpStatus.BAD_REQUEST,

                "INVALID_WEBHOOK",

                "Gecersiz odeme bildirimi"
            );
        }
    }

    private boolean validText(

            String value,

            int maxLength

    ) {

        return value != null

                && !value.isBlank()

                && value.length() <= maxLength;
    }

    private void validateExistingEvent(

            PaymentWebhookEvent event,

            Payment payment,

            VerifiedPaymentWebhook webhook

    ) {

        if (!event.isSignatureVerified()

                || event.getPayment() == null

                || !Objects.equals(

                    event.getPayment().getId(),

                    payment.getId()
                )

                || !Objects.equals(

                    event.getPayloadHash(),

                    webhook.payloadHash()
                )

                || !Objects.equals(

                    event.getEventType(),

                    webhook.eventType()
                )) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "WEBHOOK_EVENT_CONFLICT",

                "Odeme bildirimi bilgileri uyusmuyor"
            );
        }
    }

    private PaymentWebhookEvent lockEvent(
            Long eventId
    ) {

        return webhookRepository

                .findByIdForUpdate(eventId)

                .orElseThrow(() -> new ApiException(

                    HttpStatus.NOT_FOUND,

                    "WEBHOOK_EVENT_NOT_FOUND",

                    "Odeme bildirimi bulunamadi"
                ));
    }
    
    @Transactional
    public PaymentWebhookContext prepareRetry(

            Long eventId,

            Instant threshold,

            int maxAttempts

    ) {

        PaymentWebhookEvent event =
                lockEvent(eventId);

        if (event.isTerminal()

                || !event.isSignatureVerified()

                || event.getPayment() == null

                || event.getAttemptCount() >= maxAttempts

                || event.getUpdatedAt().isAfter(threshold)) {

            return new PaymentWebhookContext(

                event.getId(),

                null,

                false
            );
        }

        boolean retryable =

                event.getStatus()
                    == PaymentWebhookStatus.FAILED

                || event.getStatus()
                    == PaymentWebhookStatus.PROCESSING

                || event.getStatus()
                    == PaymentWebhookStatus.RECEIVED;

        if (!retryable) {

            return new PaymentWebhookContext(

                event.getId(),

                null,

                false
            );
        }

        event.setStatus(
            PaymentWebhookStatus.PROCESSING
        );

        event.setAttemptCount(
            event.getAttemptCount() + 1
        );

        event.setErrorMessage(null);

        webhookRepository.saveAndFlush(event);

        return new PaymentWebhookContext(

            event.getId(),

            event.getPayment().getId(),

            true
        );
    }
}