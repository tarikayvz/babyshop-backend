package babyshop.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.returns.AdminReturnResponse;
import babyshop.dto.returns.ReturnRefundContext;

import babyshop.entity.ReturnRequest;
import babyshop.entity.ReturnItem;
import babyshop.entity.Payment;
import babyshop.entity.PaymentRefund;
import babyshop.entity.User;

import babyshop.enums.ReturnType;
import babyshop.enums.ReturnStatus;
import babyshop.enums.ReturnItemStatus;
import babyshop.enums.ReturnHistorySource;
import babyshop.enums.PaymentAttemptStatus;
import babyshop.enums.PaymentRefundStatus;
import babyshop.enums.PaymentProviderType;

import babyshop.exception.ApiException;

import babyshop.repository.ReturnRequestRepository;
import babyshop.repository.ReturnItemRepository;
import babyshop.repository.PaymentRepository;
import babyshop.repository.PaymentRefundRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReturnRefundTransactionService {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final ReturnAccessService accessService;

    private final ReturnStateMachine stateMachine;

    private final ReturnRequestRepository returnRepository;

    private final ReturnItemRepository itemRepository;

    private final PaymentRepository paymentRepository;

    private final PaymentRefundRepository refundRepository;

    private final ReturnHistoryService historyService;

    private final ReturnQueryService queryService;

    // ==========================================
    // PREPARE REFUND
    // ==========================================

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ReturnRefundContext prepareRefund(

            Long adminId,
            Long returnId) {

        accessService.lockActiveAdmin(adminId);

        ReturnRequest request =
                accessService.lockAdminReturn(returnId);

        if (request.getReturnType()
                != ReturnType.REFUND) {

            throw conflict(

                    "INVALID_RETURN_TYPE",

                    "Bu talep para iadesi talebi degil"
            );
        }

        if (request.isFullyRefunded()

                && (request.getStatus()
                        == ReturnStatus.REFUNDED

                    || request.getStatus()
                        == ReturnStatus.COMPLETED)) {

            return new ReturnRefundContext(

                    returnId,

                    request.hasRefundPayment()
                            ? request.getRefundPayment().getId()
                            : null,

                    request.getRefundIdempotencyKey(),

                    request.getApprovedRefundAmount(),

                    buildReason(request),

                    true
            );
        }

        boolean recovering = request.getStatus() == ReturnStatus.REQUIRES_REVIEW;

        if (request.getStatus() != ReturnStatus.REFUND_PENDING
                && !recovering) {

            throw conflict(

                    "RETURN_NOT_REFUND_PENDING",

                    "Iade talebi para iadesine uygun degil"
            );
        }

        if (recovering && (!request.hasRefundPayment()
                || !request.hasRefundIdempotencyKey())) {
            throw conflict("RETURN_REFUND_NOT_INITIALIZED",
                    "Kurtarilacak odeme iadesi bulunamadi");
        }

        List<ReturnItem> items = itemRepository

                .findAllByReturnRequestIdForUpdate(
                        returnId
                );

        BigDecimal approvedAmount =
                calculateAcceptedAmount(items);

        if (approvedAmount.signum() <= 0) {

            throw conflict(

                    "INVALID_RETURN_REFUND_AMOUNT",

                    "Iade tutari sifirdan buyuk olmali"
            );
        }

        if (approvedAmount.compareTo(
                request.getApprovedRefundAmount()) != 0) {

            throw conflict(

                    "RETURN_REFUND_AMOUNT_MISMATCH",

                    "Iade kalemleri ve toplam tutar uyusmuyor"
            );
        }

        Payment payment;

        // Ilk denemede belirlenen odeme
        // sonraki denemelerde degistirilmez.

        if (request.hasRefundPayment()) {

            payment = paymentRepository

                    .findByIdForUpdate(
                            request.getRefundPayment().getId()
                    )

                    .orElseThrow(this::paymentNotFound);

        } else {

            payment = findRefundPayment(request);
        }

        if (!payment.getOrder().getId()
                .equals(request.getOrder().getId())) {

            throw conflict(

                    "RETURN_PAYMENT_ORDER_MISMATCH",

                    "Odeme bu siparise ait degil"
            );
        }

        if (!payment.getCurrency()
                .equals(request.getCurrency())) {

            throw conflict(

                    "RETURN_REFUND_CURRENCY_MISMATCH",

                    "Odeme ve iade para birimleri uyusmuyor"
            );
        }

        String idempotencyKey =
                request.getRefundIdempotencyKey();

        if (idempotencyKey == null) {

            idempotencyKey =
                    "RETURN_REFUND_REQUEST_" + returnId;
        }

        PaymentRefund existingRefund =
                refundRepository

                .findByPaymentIdAndIdempotencyKey(

                        payment.getId(),

                        idempotencyKey
                )

                .orElse(null);

        if (recovering) {
            if (existingRefund == null) {
                throw conflict("PAYMENT_REFUND_NOT_FOUND",
                        "Kurtarilacak odeme iadesi bulunamadi");
            }
            if (existingRefund.getStatus() != PaymentRefundStatus.SUCCEEDED
                    && (payment.getProvider() != PaymentProviderType.MOCK
                        || (existingRefund.getStatus() != PaymentRefundStatus.REQUIRES_REVIEW
                            && existingRefund.getStatus() != PaymentRefundStatus.PROCESSING))) {
                throw conflict("REFUND_RETRY_NOT_SUPPORTED",
                        "Bu odeme iadesi yeniden denenemez; saglayici sonucu dogrulanmali");
            }
        }

        if (existingRefund != null) {
            if (!Objects.equals(existingRefund.getReason(), buildReason(request))
                    || (request.getPaymentRefund() != null
                        && !Objects.equals(request.getPaymentRefund().getId(), existingRefund.getId()))) {
                throw conflict("EXISTING_REFUND_MISMATCH",
                        "Mevcut odeme iadesi bu talep ile uyusmuyor");
            }
        }

        if (existingRefund == null) {

            validateRefundableAmount(

                    payment,

                    approvedAmount
            );

        } else {

            validateExistingRefund(

                    existingRefund,

                    approvedAmount,

                    request.getCurrency()
            );
        }

        request.setRefundPayment(payment);

        request.setRefundIdempotencyKey(
                idempotencyKey
        );

        returnRepository.saveAndFlush(request);

        return new ReturnRefundContext(

                returnId,

                payment.getId(),

                idempotencyKey,

                approvedAmount,

                buildReason(request),

                false
        );
    }

    // ==========================================
    // SYNCHRONIZE REFUND RESULT
    // ==========================================

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AdminReturnResponse synchronizeRefund(

            Long adminId,

            Long returnId) {

        User admin =
                accessService.lockActiveAdmin(adminId);

        ReturnRequest request =
                accessService.lockAdminReturn(returnId);

        if (!request.hasRefundPayment()
                || !request.hasRefundIdempotencyKey()) {

            throw conflict(

                    "RETURN_REFUND_NOT_INITIALIZED",

                    "Para iadesi henuz baslatilmadi"
            );
        }

        List<ReturnItem> items = itemRepository

                .findAllByReturnRequestIdForUpdate(
                        returnId
                );

        Payment payment = paymentRepository

                .findByIdForUpdate(
                        request.getRefundPayment().getId()
                )

                .orElseThrow(this::paymentNotFound);

        PaymentRefund refund = refundRepository

                .findByPaymentIdAndIdempotencyKey(

                        payment.getId(),

                        request.getRefundIdempotencyKey()
                )

                .orElseThrow(() -> conflict(

                        "PAYMENT_REFUND_NOT_FOUND",

                        "Odeme iadesi kaydi bulunamadi"
                ));

        refund = refundRepository

                .findByIdForUpdate(refund.getId())

                .orElseThrow(() -> conflict(

                        "PAYMENT_REFUND_NOT_FOUND",

                        "Odeme iadesi kaydi bulunamadi"
                ));

        validateExistingRefund(

                refund,

                request.getApprovedRefundAmount(),

                request.getCurrency()
        );

        if (request.getReturnType() != ReturnType.REFUND
                || !Objects.equals(payment.getOrder().getId(), request.getOrder().getId())
                || !Objects.equals(payment.getCurrency(), request.getCurrency())
                || !Objects.equals(refund.getReason(), buildReason(request))
                || (request.getPaymentRefund() != null
                    && !Objects.equals(request.getPaymentRefund().getId(), refund.getId()))) {
            throw conflict("EXISTING_REFUND_MISMATCH",
                    "Odeme iadesi bu talep ile uyusmuyor");
        }

        request.setPaymentRefund(refund);

        if (request.getStatus()
                == ReturnStatus.COMPLETED

                && request.isFullyRefunded()) {

            return queryService.getAdminReturn(returnId);
        }

        switch (refund.getStatus()) {

            case SUCCEEDED -> completeReturn(

                    request,

                    refund,

                    items,

                    admin
            );

            case PENDING, PROCESSING -> {

                // Odeme saglayicisinin sonucu beklenir.

                returnRepository.saveAndFlush(request);
            }

            case FAILED,
                 CANCELLED,
                 REQUIRES_REVIEW -> {

                markRequiresReview(request, admin);
            }
        }

        return queryService.getAdminReturn(returnId);
    }

    // ==========================================
    // COMPLETE SUCCESSFUL REFUND
    // ==========================================

    private void completeReturn(

            ReturnRequest request,

            PaymentRefund refund,

            List<ReturnItem> items,

            User admin) {

        if (refund.getStatus()
                != PaymentRefundStatus.SUCCEEDED) {

            throw conflict(

                    "PAYMENT_REFUND_NOT_SUCCEEDED",

                    "Para iadesi basarili degil"
            );
        }

        if (request.getStatus()
                != ReturnStatus.REFUND_PENDING

                && request.getStatus()
                    != ReturnStatus.REQUIRES_REVIEW

                && request.getStatus()
                    != ReturnStatus.REFUNDED) {

            throw conflict(

                    "INVALID_RETURN_REFUND_STATUS",

                    "Iade durumu tamamlanmaya uygun degil"
            );
        }

        request.setRefundedAmount(
                refund.getAmount()
        );

        if (request.getStatus()
                != ReturnStatus.REFUNDED) {

            changeStatus(

                    request,

                    ReturnStatus.REFUNDED,

                    "Para iadesi basariyla gerceklestirildi",

                    admin
            );
        }

        for (ReturnItem item : items) {

            if (item.getStatus()
                    == ReturnItemStatus.ACCEPTED) {

                item.setStatus(
                        ReturnItemStatus.COMPLETED
                );
            }
        }

        itemRepository.saveAll(items);

        request.setCompletedAt(Instant.now());

        changeStatus(

                request,

                ReturnStatus.COMPLETED,

                "Iade islemi tamamlandi",

                admin
        );
    }

    // ==========================================
    // UNKNOWN OR FAILED REFUND
    // ==========================================

    private void markRequiresReview(

            ReturnRequest request,

            User admin) {

        if (request.getStatus()
                == ReturnStatus.REQUIRES_REVIEW) {

            returnRepository.saveAndFlush(request);

            return;
        }

        changeStatus(

                request,

                ReturnStatus.REQUIRES_REVIEW,

                "Para iadesi sonucu ek inceleme gerektiriyor",

                admin
        );
    }

    // ==========================================
    // FIND ORIGINAL PAYMENT
    // ==========================================

    private Payment findRefundPayment(
            ReturnRequest request) {

        List<Payment> payments = paymentRepository

                .findByOrderIdOrderByCreatedAtDescIdDesc(
                        request.getOrder().getId()
                );

        List<Payment> capturedPayments = payments

                .stream()

                .filter(payment ->

                        payment.getStatus()
                            == PaymentAttemptStatus.SUCCEEDED

                        || payment.getStatus()
                            == PaymentAttemptStatus.PARTIALLY_REFUNDED

                        || payment.getStatus()
                            == PaymentAttemptStatus.REFUNDED
                )

                .toList();

        if (capturedPayments.size() != 1) {

            throw conflict(

                    "AMBIGUOUS_RETURN_PAYMENT",

                    "Siparisin basarili odemesi kesin olarak belirlenemedi"
            );
        }

        return paymentRepository

                .findByIdForUpdate(
                        capturedPayments.getFirst().getId()
                )

                .orElseThrow(this::paymentNotFound);
    }

    // ==========================================
    // AMOUNT VALIDATION
    // ==========================================

    private BigDecimal calculateAcceptedAmount(
            List<ReturnItem> items) {

        return items.stream()

                .filter(item ->

                        item.getStatus()
                            == ReturnItemStatus.ACCEPTED

                        || item.getStatus()
                            == ReturnItemStatus.COMPLETED
                )

                .map(ReturnItem::getApprovedRefundAmount)

                .reduce(

                        BigDecimal.ZERO,

                        BigDecimal::add
                );
    }

    private void validateRefundableAmount(

            Payment payment,

            BigDecimal amount) {

        if (payment.getStatus()
                    != PaymentAttemptStatus.SUCCEEDED

                && payment.getStatus()
                    != PaymentAttemptStatus.PARTIALLY_REFUNDED) {

            throw conflict(

                    "PAYMENT_NOT_REFUNDABLE",

                    "Odeme para iadesine uygun degil"
            );
        }

        BigDecimal remaining =
                payment.getRemainingRefundableAmount();

        if (amount.compareTo(remaining) > 0) {

            throw conflict(

                    "RETURN_REFUND_AMOUNT_EXCEEDED",

                    "Iade tutari kalan odeme tutarini asiyor"
            );
        }
    }

    private void validateExistingRefund(

            PaymentRefund refund,

            BigDecimal amount,

            String currency) {

        if (refund.getAmount().compareTo(amount) != 0

                || !currency.equals(refund.getCurrency())) {

            throw conflict(

                    "EXISTING_REFUND_MISMATCH",

                    "Mevcut odeme iadesinin tutari veya para birimi uyusmuyor"
            );
        }
    }

    // ==========================================
    // STATUS MANAGEMENT
    // ==========================================

    private void changeStatus(

            ReturnRequest request,

            ReturnStatus targetStatus,

            String description,

            User admin) {

        ReturnStatus previousStatus =
                request.getStatus();

        stateMachine.validateTransition(

                previousStatus,

                targetStatus
        );

        request.setStatus(targetStatus);

        returnRepository.saveAndFlush(request);

        historyService.record(

                request,

                previousStatus,

                targetStatus,

                description,

                ReturnHistorySource.SYSTEM,

                admin
        );
    }

    private String buildReason(ReturnRequest request) {

        return "Urun iadesi: "
                + request.getReturnNumber();
    }

    private ApiException paymentNotFound() {

        return new ApiException(

                HttpStatus.NOT_FOUND,

                "RETURN_PAYMENT_NOT_FOUND",

                "Iadeye ait odeme bulunamadi"
        );
    }

    private ApiException conflict(

            String code,

            String message) {

        return new ApiException(

                HttpStatus.CONFLICT,

                code,

                message
        );
    }
}