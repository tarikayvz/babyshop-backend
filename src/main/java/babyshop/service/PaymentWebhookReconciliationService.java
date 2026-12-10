package babyshop.service;

import java.time.Instant;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;

import org.springframework.data.domain.PageRequest;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.payment.PaymentResponse;

import babyshop.enums.PaymentAttemptStatus;
import babyshop.enums.PaymentWebhookStatus;

import babyshop.payment.dto.PaymentWebhookContext;

import babyshop.repository.PaymentWebhookEventRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentWebhookReconciliationService {

    private static final List<PaymentWebhookStatus>
            RETRY_STATUSES = List.of(

                PaymentWebhookStatus.RECEIVED,

                PaymentWebhookStatus.PROCESSING,

                PaymentWebhookStatus.FAILED
            );

    private final PaymentWebhookEventRepository
            webhookRepository;

    private final PaymentWebhookTransactionService
            webhookTransactionService;

    private final PaymentVerificationService
            verificationService;

    @Value("${app.payment.webhook-retry.max-attempts:5}")
    private int maxAttempts;

    @Value("${app.payment.webhook-retry.batch-size:50}")
    private int batchSize;

    @Value("${app.payment.webhook-retry.stale-seconds:120}")
    private long staleSeconds;

    @Transactional(propagation = Propagation.NEVER)
    public void reconcileWebhooks() {

        int safeMaxAttempts =
                Math.max(1, Math.min(maxAttempts, 20));

        int safeBatchSize =
                Math.max(1, Math.min(batchSize, 500));

        Instant threshold = Instant.now()

                .minusSeconds(
                    Math.max(60, staleSeconds)
                );

        List<Long> eventIds = webhookRepository

                .findReconciliationEventIds(

                    RETRY_STATUSES,

                    safeMaxAttempts,

                    threshold,

                    PageRequest.of(0, safeBatchSize)
                );

        for (Long eventId : eventIds) {

            try {

                PaymentWebhookContext context =
                        webhookTransactionService.prepareRetry(

                            eventId,

                            threshold,

                            safeMaxAttempts
                        );

                if (!context.processingRequired()) {

                    continue;
                }

                PaymentResponse response =
                        verificationService.verifyPayment(
                            context.paymentId()
                        );

                if (response.status()
                        == PaymentAttemptStatus.REQUIRES_REVIEW

                        || response.status()
                            == PaymentAttemptStatus.PROCESSING

                        || response.status()
                            == PaymentAttemptStatus.PENDING) {

                    webhookTransactionService.markFailed(
                        eventId
                    );

                } else {

                    webhookTransactionService.markProcessed(
                        eventId
                    );
                }

            } catch (RuntimeException exception) {

                log.error(

                    "Webhook reconciliation failed. "
                    + "eventId={}, exceptionType={}",

                    eventId,

                    exception.getClass().getSimpleName()
                );

                try {

                    webhookTransactionService.markFailed(
                        eventId
                    );

                } catch (RuntimeException updateException) {

                    log.error(

                        "Webhook status update failed. eventId={}",

                        eventId
                    );
                }
            }
        }
    }
}