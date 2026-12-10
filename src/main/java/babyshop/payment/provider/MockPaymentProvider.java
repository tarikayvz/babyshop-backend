package babyshop.payment.provider;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import org.springframework.context.annotation.Profile;

import org.springframework.stereotype.Component;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.enums.PaymentProviderType;
import babyshop.enums.ProviderPaymentStatus;
import babyshop.enums.ProviderRefundStatus;

import babyshop.payment.PaymentProvider;

import babyshop.payment.dto.ProviderInitializeRequest;
import babyshop.payment.dto.ProviderInitializeResult;

import babyshop.payment.dto.ProviderVerifyRequest;
import babyshop.payment.dto.ProviderVerifyResult;

import babyshop.payment.dto.ProviderRefundRequest;
import babyshop.payment.dto.ProviderRefundResult;

import babyshop.payment.mock.MockPaymentRepository;
import babyshop.payment.mock.MockPaymentSession;
import babyshop.payment.mock.MockPaymentRefund;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
@Profile("dev & !prod & !production")
@ConditionalOnProperty(
        prefix = "app.payment.mock",
        name = "enabled",
        havingValue = "true"
)
public class MockPaymentProvider implements PaymentProvider {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final MockPaymentRepository repository;

    @Value("${app.payment.mock.checkout-base-url:http://localhost:3000/mock-payment}")
    private String checkoutBaseUrl;

    // ==========================================
    // PROVIDER TYPE
    // ==========================================

    @Override
    public PaymentProviderType getType() {

        return PaymentProviderType.MOCK;
    }

    // ==========================================
    // INITIALIZE PAYMENT
    // ==========================================

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public ProviderInitializeResult initialize(
            ProviderInitializeRequest request
    ) {

        if (request == null
                || request.paymentNumber() == null
                || request.paymentNumber().isBlank()
                || request.amount() == null
                || request.amount().signum() <= 0
                || request.amount().scale() > 2
                || !"TRY".equals(request.currency())
                || request.expiresAt() == null) {

            return initializeFailure(
                    "INVALID_PAYMENT_REQUEST",
                    "Gecersiz odeme bilgileri"
            );
        }

        MockPaymentSession existing = repository
                .findByPaymentNumberForUpdate(
                        request.paymentNumber()
                )
                .orElse(null);

        if (existing != null) {

            return replayInitialization(
                    existing,
                    request
            );
        }

        if (!Instant.now().isBefore(
                request.expiresAt())) {

            return initializeFailure(
                    "PAYMENT_EXPIRED",
                    "Odeme suresi dolmus"
            );
        }

        MockPaymentSession session =
                new MockPaymentSession(

                    request.paymentNumber(),

                    "MOCK-PAY-" + UUID.randomUUID(),

                    "MOCK-SESSION-" + UUID.randomUUID(),

                    request.amount(),

                    request.currency(),

                    ProviderPaymentStatus.PENDING,

                    BigDecimal.ZERO,

                    request.expiresAt(),

                    null
                );

        repository.createSession(session);

        MockPaymentSession savedSession =
                requireSessionForUpdate(
                        request.paymentNumber()
                );

        return replayInitialization(
                savedSession,
                request
        );
    }

    // ==========================================
    // REPLAY INITIALIZATION
    // ==========================================

    private ProviderInitializeResult replayInitialization(

            MockPaymentSession session,

            ProviderInitializeRequest request

    ) {

        if (session.amount().compareTo(
                request.amount()) != 0

                || !session.currency().equals(
                        request.currency())) {

            return initializeFailure(

                    "IDEMPOTENCY_CONFLICT",

                    "Odeme bilgileri degistirilemez"
            );
        }

        session = refreshExpiration(session);

        return buildInitializeResult(session);
    }

    // ==========================================
    // VERIFY PAYMENT
    // ==========================================

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public ProviderVerifyResult verify(
            ProviderVerifyRequest request
    ) {

        MockPaymentSession session = repository
                .findByPaymentNumberForUpdate(
                        request.paymentNumber()
                )
                .orElse(null);

        if (session == null) {

            return unknownPayment(
                    request.paymentNumber()
            );
        }

        if (request.providerPaymentId() != null

                && !session.providerPaymentId().equals(
                        request.providerPaymentId())) {

            return unknownPayment(
                    request.paymentNumber()
            );
        }

        if (request.providerSessionId() != null

                && !session.sessionId().equals(
                        request.providerSessionId())) {

            return unknownPayment(
                    request.paymentNumber()
            );
        }

        session = refreshExpiration(session);

        return buildVerifyResult(session);
    }

    // ==========================================
    // SIMULATE SUCCESSFUL PAYMENT
    // ==========================================

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public ProviderVerifyResult simulateSuccess(
            String paymentNumber
    ) {

        MockPaymentSession session =
                requireSessionForUpdate(paymentNumber);

        session = refreshExpiration(session);

        if (session.isPending()) {

            repository.markSucceeded(
                    paymentNumber,
                    Instant.now()
            );
        }

        session = requireSessionForUpdate(
                paymentNumber
        );

        session = refreshExpiration(session);

        return buildVerifyResult(session);
    }

    // ==========================================
    // SIMULATE FAILED PAYMENT
    // ==========================================

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public ProviderVerifyResult simulateFailure(
            String paymentNumber
    ) {

        MockPaymentSession session =
                requireSessionForUpdate(paymentNumber);

        session = refreshExpiration(session);

        if (session.isPending()) {

            repository.markFailed(paymentNumber);
        }

        session = requireSessionForUpdate(
                paymentNumber
        );

        session = refreshExpiration(session);

        return buildVerifyResult(session);
    }

    // ==========================================
    // REFUND
    // ==========================================

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public ProviderRefundResult refund(
            ProviderRefundRequest request
    ) {

        if (request == null) {

            throw new IllegalArgumentException(
                    "Refund request is required"
            );
        }

        if (request.amount() == null

                || request.amount().signum() <= 0

                || request.amount().scale() > 2

                || request.refundNumber() == null

                || request.refundNumber().isBlank()

                || request.paymentNumber() == null

                || request.paymentNumber().isBlank()

                || request.providerPaymentId() == null

                || !"TRY".equals(request.currency())

                || request.reason() == null

                || request.reason().isBlank()

                || request.reason().length() > 500) {

            return refundFailure(

                    request,

                    "INVALID_REFUND_REQUEST",

                    "Gecersiz iade bilgileri"
            );
        }

        // PAYMENT ROW LOCK

        MockPaymentSession session = repository
                .findByPaymentNumberForUpdate(
                        request.paymentNumber()
                )
                .orElse(null);

        if (session == null) {

            return unknownRefund(

                    request,

                    "PAYMENT_NOT_FOUND",

                    "Odeme oturumu bulunamadi"
            );
        }

        // VERIFY ORIGINAL PAYMENT

        if (!session.isSucceeded()

                || !session.providerPaymentId().equals(
                        request.providerPaymentId())

                || !session.currency().equals(
                        request.currency())) {

            return refundFailure(

                    request,

                    "PAYMENT_NOT_REFUNDABLE",

                    "Odeme iade edilebilir degil"
            );
        }

        // IDEMPOTENCY CHECK

        MockPaymentRefund existing = repository
                .findByRefundNumber(
                        request.refundNumber()
                )
                .orElse(null);

        if (existing != null) {

            if (!existing.paymentNumber().equals(
                    request.paymentNumber())

                    || existing.amount().compareTo(
                            request.amount()) != 0

                    || !existing.currency().equals(
                            request.currency())

                    || !Objects.equals(
                            existing.reason(),
                            request.reason().trim())) {

                return refundFailure(

                        request,

                        "IDEMPOTENCY_CONFLICT",

                        "Iade bilgileri degistirilemez"
                );
            }

            return buildRefundResult(existing);
        }

        // CHECK REMAINING AMOUNT

        BigDecimal remaining =
                session.getRemainingRefundableAmount();

        if (request.amount().compareTo(remaining) > 0) {

            return refundFailure(

                    request,

                    "REFUND_AMOUNT_EXCEEDED",

                    "Iade tutari kalan tutari asiyor"
            );
        }

        // ATOMIC AMOUNT UPDATE

        boolean updated =
                repository.increaseRefundedAmount(

                        session.paymentNumber(),

                        request.amount()
                );

        if (!updated) {

            return refundFailure(

                    request,

                    "REFUND_AMOUNT_EXCEEDED",

                    "Iade tutari guncellenemedi"
            );
        }

        // CREATE PERSISTENT REFUND RECORD

        MockPaymentRefund refund =
                new MockPaymentRefund(

                    request.refundNumber(),

                    session.paymentNumber(),

                    "MOCK-REFUND-" + UUID.randomUUID(),

                    request.amount(),

                    request.currency(),

                    request.reason().trim(),

                    Instant.now()
                );

        repository.createRefund(refund);

        return buildRefundResult(refund);
    }

    // ==========================================
    // BUILD INITIALIZE RESULT
    // ==========================================

    private ProviderInitializeResult buildInitializeResult(
            MockPaymentSession session
    ) {

        String checkoutUrl = session.isPending()

                ? checkoutBaseUrl + "/" + session.sessionId()

                : null;

        return new ProviderInitializeResult(

                session.status(),

                session.providerPaymentId(),

                session.sessionId(),

                checkoutUrl,

                null,

                null
        );
    }

    // ==========================================
    // BUILD VERIFY RESULT
    // ==========================================

    private ProviderVerifyResult buildVerifyResult(
            MockPaymentSession session
    ) {

        BigDecimal paidAmount = session.isSucceeded()

                ? session.amount()

                : BigDecimal.ZERO;

        return new ProviderVerifyResult(

                session.status(),

                session.paymentNumber(),

                session.providerPaymentId(),

                paidAmount,

                session.currency(),

                session.paidAt(),

                null,

                null
        );
    }

    // ==========================================
    // BUILD REFUND RESULT
    // ==========================================

    private ProviderRefundResult buildRefundResult(
            MockPaymentRefund refund
    ) {

        return new ProviderRefundResult(

                ProviderRefundStatus.SUCCEEDED,

                refund.refundNumber(),

                refund.providerRefundId(),

                refund.amount(),

                refund.currency(),

                refund.completedAt(),

                null,

                null
        );
    }

    // ==========================================
    // REFRESH EXPIRATION
    // ==========================================

    private MockPaymentSession refreshExpiration(
            MockPaymentSession session
    ) {

        if (session.isPending()) {

            boolean expired =
                    repository.markExpired(
                            session.paymentNumber()
                    );

            if (expired) {

                return requireSessionForUpdate(
                        session.paymentNumber()
                );
            }
        }

        return session;
    }

    // ==========================================
    // REQUIRE SESSION
    // ==========================================

    private MockPaymentSession requireSessionForUpdate(
            String paymentNumber
    ) {

        return repository
                .findByPaymentNumberForUpdate(
                        paymentNumber
                )
                .orElseThrow(() ->
                    new IllegalArgumentException(
                        "Mock payment session not found"
                    )
                );
    }

    // ==========================================
    // INITIALIZE FAILURE
    // ==========================================

    private ProviderInitializeResult initializeFailure(

            String code,

            String message

    ) {

        return new ProviderInitializeResult(

                ProviderPaymentStatus.FAILED,

                null,

                null,

                null,

                code,

                message
        );
    }

    // ==========================================
    // UNKNOWN PAYMENT
    // ==========================================

    private ProviderVerifyResult unknownPayment(
            String paymentNumber
    ) {

        return new ProviderVerifyResult(

                ProviderPaymentStatus.UNKNOWN,

                paymentNumber,

                null,

                BigDecimal.ZERO,

                null,

                null,

                "PAYMENT_UNKNOWN",

                "Odeme sonucu dogrulanamadi"
        );
    }

    // ==========================================
    // UNKNOWN REFUND
    // ==========================================

    private ProviderRefundResult unknownRefund(

            ProviderRefundRequest request,

            String code,

            String message

    ) {

        return new ProviderRefundResult(

                ProviderRefundStatus.UNKNOWN,

                request.refundNumber(),

                null,

                BigDecimal.ZERO,

                request.currency(),

                null,

                code,

                message
        );
    }

    // ==========================================
    // REFUND FAILURE
    // ==========================================

    private ProviderRefundResult refundFailure(

            ProviderRefundRequest request,

            String code,

            String message

    ) {

        return new ProviderRefundResult(

                ProviderRefundStatus.FAILED,

                request.refundNumber(),

                null,

                BigDecimal.ZERO,

                request.currency(),

                null,

                code,

                message
        );
    }
}