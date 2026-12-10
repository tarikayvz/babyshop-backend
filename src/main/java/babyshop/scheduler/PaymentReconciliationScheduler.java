package babyshop.scheduler;

import org.springframework.beans.factory.annotation.Value;

import org.springframework.scheduling.annotation.Scheduled;

import org.springframework.stereotype.Component;

import babyshop.service.PaymentReconciliationService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentReconciliationScheduler {

    private final PaymentReconciliationService
            reconciliationService;

    @Value("${app.payment.reconciliation.enabled:true}")
    private boolean enabled;

    @Scheduled(

        fixedDelayString =
            "${app.payment.reconciliation.check-ms:60000}",

        initialDelayString =
            "${app.payment.reconciliation.initial-delay-ms:30000}"
    )
    public void reconcilePayments() {

        if (!enabled) {

            return;
        }

        try {

            reconciliationService.reconcilePayments();

        } catch (RuntimeException exception) {

            log.error(

                "Payment reconciliation scheduler failed. "
                + "exceptionType={}",

                exception.getClass().getSimpleName()
            );
        }
    }
}