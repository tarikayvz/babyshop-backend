package babyshop.service;

import java.time.Instant;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;

import babyshop.entity.Order;
import babyshop.entity.Payment;
import babyshop.entity.PaymentTransaction;

import babyshop.enums.OrderStatus;
import babyshop.enums.OrderStockStatus;
import babyshop.enums.PaymentStatus;
import babyshop.enums.PaymentAttemptStatus;
import babyshop.enums.PaymentTransactionType;
import babyshop.enums.ProviderPaymentStatus;

import babyshop.exception.ApiException;

import babyshop.repository.OrderRepository;
import babyshop.repository.PaymentRepository;
import babyshop.repository.PaymentTransactionRepository;

import babyshop.mapper.PaymentMapper;

import babyshop.dto.payment.PaymentResponse;

import babyshop.payment.dto.PaymentVerificationContext;
import babyshop.payment.dto.ProviderVerifyRequest;
import babyshop.payment.dto.ProviderVerifyResult;

import lombok.RequiredArgsConstructor;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

@Service
@RequiredArgsConstructor
public class PaymentVerificationTransactionService {

    private final NotificationEventService notificationEventService;

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final Set<PaymentAttemptStatus>
            CAPTURED_STATUSES = EnumSet.of(

                PaymentAttemptStatus.SUCCEEDED,

                PaymentAttemptStatus.REFUND_PENDING,

                PaymentAttemptStatus.PARTIALLY_REFUNDED,

                PaymentAttemptStatus.REFUNDED
            );

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final OrderRepository orderRepository;

    private final PaymentRepository paymentRepository;

    private final PaymentTransactionRepository
            transactionRepository;

    private final PaymentTransactionService
            transactionService;

    private final OrderStatusService orderStatusService;

    private final PaymentMapper paymentMapper;
    
    private final EntityManager entityManager;

    // ==========================================
    // PREPARE VERIFICATION
    // ==========================================

    @Transactional
    public PaymentVerificationContext prepareVerification(
            Long paymentId
    ) {

        Payment existing = paymentRepository

                .findById(paymentId)

                .orElseThrow(this::paymentNotFound);

        Long orderId = existing.getOrder().getId();

        lockOrder(orderId);

        Payment payment = lockPayment(paymentId);
        
        entityManager.refresh(
        	    payment,
        	    LockModeType.PESSIMISTIC_WRITE
        	);

        PaymentTransaction transaction =
                transactionService.createTransaction(

                    payment,

                    PaymentTransactionType.VERIFY,

                    payment.getAmount(),

                    "Odeme saglayicisindan sonuc sorgulaniyor"
                );
        
        payment.setUpdatedAt(Instant.now());

        paymentRepository.saveAndFlush(payment);

        ProviderVerifyRequest request =
                new ProviderVerifyRequest(

                    payment.getPaymentNumber(),

                    payment.getProviderPaymentId(),

                    payment.getProviderSessionId()
                );

        return new PaymentVerificationContext(

                payment.getId(),

                orderId,

                transaction.getId(),

                payment.getProvider(),

                request
        );
    }

    // ==========================================
    // COMPLETE VERIFICATION
    // ==========================================

    @Transactional
    public PaymentResponse completeVerification(

            PaymentVerificationContext context,

            ProviderVerifyResult result

    ) {

        Order order = lockOrder(context.orderId());

        Payment payment = lockPayment(
                context.paymentId()
        );

        PaymentTransaction transaction =
                findTransaction(context);

        // Basarili veya iade edilmis odemeleri
        // eski bildirimlerle geriye dusurme.
        
        if (result == null
                || result.status()
                    != ProviderPaymentStatus.SUCCEEDED) {

            boolean newerVerificationExists =
                    transactionRepository

                        .findFirstByPaymentIdAndTransactionTypeOrderByCreatedAtDescIdDesc(

                            payment.getId(),

                            PaymentTransactionType.VERIFY
                        )

                        .map(latest ->
                            latest.getId() > transaction.getId()
                        )

                        .orElse(false);

            if (newerVerificationExists) {

                transactionService.markUnknown(

                    transaction,

                    "STALE_VERIFICATION_RESULT",

                    "Daha yeni bir odeme sorgusu mevcut"
                );

                return paymentMapper.toResponse(payment);
            }
        }
        if (payment.getPaidAt() != null

                && payment.getStatus()
                    == PaymentAttemptStatus.REQUIRES_REVIEW) {

            if (isValidSuccessfulResult(payment, result)) {

                transactionService.markSucceeded(

                    transaction,

                    result.providerPaymentId()
                );

            } else {

                transactionService.markUnknown(

                    transaction,

                    "CAPTURED_PAYMENT_UNDER_REVIEW",

                    "Dogrulanmis tahsilat bilgisi korundu"
                );
            }

            return paymentMapper.toResponse(payment);
        }

        if (CAPTURED_STATUSES.contains(
                payment.getStatus())) {

            if (isValidSuccessfulResult(
                    payment, result)) {

                transactionService.markSucceeded(

                    transaction,

                    result.providerPaymentId()
                );

            } else {

                transactionService.markUnknown(

                    transaction,

                    "ALREADY_CAPTURED",

                    "Mevcut tahsilat durumu korundu"
                );
            }

            return paymentMapper.toResponse(payment);
        }

        if (result == null || result.status() == null) {

            markReview(

                payment,

                transaction,

                "INVALID_PROVIDER_RESPONSE"
            );

            return paymentMapper.toResponse(payment);
        }

        if (!Objects.equals(

                payment.getPaymentNumber(),

                result.paymentNumber()

        )) {

            markReview(

                payment,

                transaction,

                "PAYMENT_REFERENCE_MISMATCH"
            );

            return paymentMapper.toResponse(payment);
        }

        if (payment.getProviderPaymentId() != null

                && result.providerPaymentId() != null

                && !payment.getProviderPaymentId().equals(
                    result.providerPaymentId())) {

            markReview(

                payment,

                transaction,

                "PROVIDER_REFERENCE_MISMATCH"
            );

            return paymentMapper.toResponse(payment);
        }

        switch (result.status()) {

            case SUCCEEDED -> handleSuccess(

                order,

                payment,

                transaction,

                result
            );

            case FAILED, CANCELLED, EXPIRED ->

                handleUnsuccessfulPayment(

                    payment,

                    transaction,

                    result.status()
                );

            case PENDING -> {

                // Daha once tahsilat tespit edildiyse
                // gecikmis PENDING sonucu durumu bozmasin.

                transactionService.markSucceeded(

                    transaction,

                    result.providerPaymentId()
                );
            }

            case UNKNOWN -> markReview(

                payment,

                transaction,

                "PAYMENT_RESULT_UNKNOWN"
            );
        }

        paymentRepository.saveAndFlush(payment);

        return paymentMapper.toResponse(payment);
    }

    // ==========================================
    // SUCCESSFUL PAYMENT
    // ==========================================

    private void handleSuccess(

            Order order,

            Payment payment,

            PaymentTransaction transaction,

            ProviderVerifyResult result

    ) {

        if (!isValidSuccessfulResult(
                payment, result)) {

            markReview(

                payment,

                transaction,

                "PAYMENT_VERIFICATION_MISMATCH"
            );

            return;
        }

        payment.setProviderPaymentId(
                result.providerPaymentId()
        );

        payment.setPaidAt(result.paidAt());

        payment.setCheckoutUrl(null);

        boolean orderPayable =

                order.getStatus()
                    == OrderStatus.PENDING_PAYMENT

                && order.getPaymentStatus()
                    == PaymentStatus.PENDING

                && order.getStockStatus()
                    == OrderStockStatus.RESERVED

                && !payment.isExpired()

                && !order.isPaymentExpired()

                && payment.getAmount().compareTo(
                    order.getTotalPrice()) == 0

                && Objects.equals(

                    payment.getCurrency(),

                    order.getCurrency()
                );

        if (!orderPayable) {

            payment.setStatus(
                PaymentAttemptStatus.REQUIRES_REVIEW
            );

            payment.setFailureCode(
                "CAPTURED_PAYMENT_REQUIRES_REVIEW"
            );

            payment.setFailureMessage(
                "Tahsilat dogrulandi ancak siparis onaylanamadi"
            );

            payment.setCheckoutUrl(null);

            paymentRepository.saveAndFlush(payment);

            transactionService.markSucceeded(

                transaction,

                result.providerPaymentId()
            );

            return;
        }

        payment.setStatus(
                PaymentAttemptStatus.SUCCEEDED
        );

        payment.setFailureCode(null);

        payment.setFailureMessage(null);

        paymentRepository.saveAndFlush(payment);

        orderStatusService.confirmVerifiedPayment(
                order.getId()
        );
        notificationEventService.paymentSucceeded(payment);

        transactionService.markSucceeded(

            transaction,

            result.providerPaymentId()
        );
    }

    // ==========================================
    // VERIFY SUCCESSFUL RESULT
    // ==========================================

    private boolean isValidSuccessfulResult(

            Payment payment,

            ProviderVerifyResult result

    ) {

        return result != null

                && result.status()
                    == ProviderPaymentStatus.SUCCEEDED

                && Objects.equals(

                    payment.getPaymentNumber(),

                    result.paymentNumber()
                )

                && result.providerPaymentId() != null

                && !result.providerPaymentId().isBlank()

                && result.providerPaymentId().length() <= 255

                && (

                    payment.getProviderPaymentId() == null

                    || payment.getProviderPaymentId().equals(
                        result.providerPaymentId())
                )

                && result.paidAmount() != null

                && payment.getAmount().compareTo(
                    result.paidAmount()) == 0

                && Objects.equals(

                    payment.getCurrency(),

                    result.currency()
                )

                && result.paidAt() != null

                && !result.paidAt().isAfter(
                    Instant.now().plusSeconds(60)
                );
    }

    // ==========================================
    // UNSUCCESSFUL PAYMENT
    // ==========================================

    private void handleUnsuccessfulPayment(

            Payment payment,

            PaymentTransaction transaction,

            ProviderPaymentStatus providerStatus

    ) {

        if (payment.getPaidAt() != null) {

            markReview(

                payment,

                transaction,

                "CONFLICTING_PROVIDER_RESULT"
            );

            return;
        }

        PaymentAttemptStatus targetStatus =
                switch (providerStatus) {

                    case FAILED ->
                        PaymentAttemptStatus.FAILED;

                    case CANCELLED ->
                        PaymentAttemptStatus.CANCELLED;

                    case EXPIRED ->
                        PaymentAttemptStatus.EXPIRED;

                    default ->
                        throw new IllegalArgumentException(
                            "Invalid provider status"
                        );
                };

        payment.setStatus(targetStatus);
        if (targetStatus == PaymentAttemptStatus.FAILED
                && payment.getOrder().getStatus() == OrderStatus.PENDING_PAYMENT
                && !payment.getOrder().isPaymentExpired()) {
            notificationEventService.paymentFailed(payment);
        }

        payment.setCheckoutUrl(null);

        payment.setFailureCode(
                "PAYMENT_" + providerStatus.name()
        );

        payment.setFailureMessage(
                "Odeme tamamlanamadi"
        );

        // Sorgulama basarili, odeme basarisiz.
        // Bu iki durum birbirinden farklidir.

        transactionService.markSucceeded(

            transaction,

            payment.getProviderPaymentId()
        );
    }

    // ==========================================
    // UNKNOWN VERIFICATION
    // ==========================================

    @Transactional
    public PaymentResponse markVerificationUnknown(
            PaymentVerificationContext context
    ) {

        lockOrder(context.orderId());

        Payment payment = lockPayment(
                context.paymentId()
        );

        PaymentTransaction transaction =
                findTransaction(context);

        if (CAPTURED_STATUSES.contains(
                payment.getStatus())) {

            transactionService.markUnknown(

                transaction,

                "PROVIDER_CONNECTION_UNKNOWN",

                "Mevcut tahsilat durumu korundu"
            );

        } else {

            markReview(

                payment,

                transaction,

                "PROVIDER_CONNECTION_UNKNOWN"
            );
        }

        return paymentMapper.toResponse(payment);
    }

    // ==========================================
    // REQUIRES REVIEW
    // ==========================================

    private void markReview(

            Payment payment,

            PaymentTransaction transaction,

            String errorCode

    ) {

        payment.setStatus(
                PaymentAttemptStatus.REQUIRES_REVIEW
        );

        payment.setCheckoutUrl(null);

        payment.setFailureCode(errorCode);

        payment.setFailureMessage(
                "Odeme sonucu incelenmeli"
        );

        transactionService.markUnknown(

            transaction,

            errorCode,

            payment.getFailureMessage()
        );

        paymentRepository.save(payment);
    }

    // ==========================================
    // LOCK HELPERS
    // ==========================================

    private Order lockOrder(Long orderId) {

        return orderRepository

                .findByIdForUpdate(orderId)

                .orElseThrow(() -> new ApiException(

                    HttpStatus.NOT_FOUND,

                    "ORDER_NOT_FOUND",

                    "Siparis bulunamadi"
                ));
    }

    private Payment lockPayment(Long paymentId) {

        return paymentRepository

                .findByIdForUpdate(paymentId)

                .orElseThrow(this::paymentNotFound);
    }

    private PaymentTransaction findTransaction(
            PaymentVerificationContext context
    ) {

        return transactionRepository

                .findByIdAndPaymentId(

                    context.transactionId(),

                    context.paymentId()
                )

                .orElseThrow(() ->
                    new IllegalStateException(
                        "Payment transaction not found"
                    )
                );
    }

    private ApiException paymentNotFound() {

        return new ApiException(

            HttpStatus.NOT_FOUND,

            "PAYMENT_NOT_FOUND",

            "Odeme bulunamadi"
        );
    }
}