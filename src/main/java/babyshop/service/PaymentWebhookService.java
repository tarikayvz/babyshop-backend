package babyshop.service;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.payment.PaymentResponse;

import babyshop.enums.PaymentAttemptStatus;

import babyshop.payment.dto.VerifiedPaymentWebhook;
import babyshop.payment.dto.PaymentWebhookContext;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentWebhookService {

    private final PaymentWebhookTransactionService
            webhookTransactionService;

    private final PaymentVerificationService
            verificationService;

    @Transactional(propagation = Propagation.NEVER)
    public void processVerifiedWebhook(
            VerifiedPaymentWebhook webhook
    ) {

        PaymentWebhookContext context =
                webhookTransactionService

                    .registerEvent(webhook);

        if (!context.processingRequired()) {

            return;
        }

        try {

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
                    context.eventId()
                );

                return;
            }

            webhookTransactionService.markProcessed(
                context.eventId()
            );

        } catch (RuntimeException exception) {

            log.error(

                "Webhook processing failed. "
                + "eventId={}, exceptionType={}",

                context.eventId(),

                exception.getClass().getSimpleName()
            );

            webhookTransactionService.markFailed(
                context.eventId()
            );

            throw exception;
        }
    }
}