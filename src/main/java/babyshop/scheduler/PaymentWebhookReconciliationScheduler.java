package babyshop.scheduler;

import org.springframework.beans.factory.annotation.Value;

import org.springframework.scheduling.annotation.Scheduled;

import org.springframework.stereotype.Component;

import babyshop.service.PaymentWebhookReconciliationService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentWebhookReconciliationScheduler {

    private final PaymentWebhookReconciliationService
            reconciliationService;

    @Value("${app.payment.webhook-retry.enabled:true}")
    private boolean enabled;

    @Scheduled(

        fixedDelayString =
            "${app.payment.webhook-retry.check-ms:120000}",

        initialDelayString =
            "${app.payment.webhook-retry.initial-delay-ms:45000}"
    )
    public void reconcileWebhooks() {

        if (!enabled) {

            return;
        }

        try {

            reconciliationService.reconcileWebhooks();

        } catch (RuntimeException exception) {

            log.error(

                "Webhook reconciliation scheduler failed. "
                + "exceptionType={}",

                exception.getClass().getSimpleName()
            );
        }
    }
}