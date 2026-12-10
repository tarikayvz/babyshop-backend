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

import babyshop.repository.PaymentRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentReconciliationService {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final List<PaymentAttemptStatus>
            RECONCILIATION_STATUSES = List.of(

                PaymentAttemptStatus.PENDING,

                PaymentAttemptStatus.PROCESSING,

                PaymentAttemptStatus.REQUIRES_REVIEW
            );

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final PaymentRepository paymentRepository;

    private final PaymentVerificationService
            verificationService;

    @Value("${app.payment.reconciliation.batch-size:50}")
    private int batchSize;

    @Value("${app.payment.reconciliation.stale-seconds:60}")
    private long staleSeconds;

    // ==========================================
    // RECONCILE PAYMENTS
    // ==========================================

    @Transactional(propagation = Propagation.NEVER)
    public void reconcilePayments() {

        int safeBatchSize =
                Math.max(1, Math.min(batchSize, 500));

        long safeStaleSeconds =
                Math.max(30, staleSeconds);

        Instant threshold = Instant.now()

                .minusSeconds(safeStaleSeconds);

        List<Long> paymentIds = paymentRepository

                .findReconciliationPaymentIds(

                    RECONCILIATION_STATUSES,

                    threshold,

                    PageRequest.of(0, safeBatchSize)
                );

        if (paymentIds.isEmpty()) {

            return;
        }

        log.info(

            "Payment reconciliation started. count={}",

            paymentIds.size()
        );

        int completed = 0;

        int failed = 0;

        for (Long paymentId : paymentIds) {

            try {

                PaymentResponse response =
                        verificationService.verifyPayment(
                            paymentId
                        );

                completed++;

                log.debug(

                    "Payment reconciled. "
                    + "paymentId={}, status={}",

                    paymentId,

                    response.status()
                );

            } catch (RuntimeException exception) {

                failed++;

                log.error(

                    "Payment reconciliation failed. "
                    + "paymentId={}, exceptionType={}",

                    paymentId,

                    exception.getClass().getSimpleName()
                );
            }
        }

        log.info(

            "Payment reconciliation finished. "
            + "completed={}, failed={}",

            completed,

            failed
        );
    }
}