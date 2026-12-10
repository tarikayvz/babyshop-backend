package babyshop.service;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import babyshop.entity.Order;
import babyshop.entity.Payment;
import babyshop.entity.PaymentRefund;
import babyshop.entity.PaymentTransaction;
import babyshop.entity.User;
import babyshop.enums.PaymentAttemptStatus;
import babyshop.enums.PaymentRefundStatus;
import babyshop.enums.PaymentStatus;
import babyshop.enums.PaymentTransactionType;
import babyshop.enums.ProviderRefundStatus;
import babyshop.enums.UserRole;
import babyshop.exception.ApiException;
import babyshop.repository.OrderRepository;
import babyshop.repository.PaymentRepository;
import babyshop.repository.PaymentRefundRepository;
import babyshop.repository.PaymentTransactionRepository;
import babyshop.repository.UserRepository;
import babyshop.mapper.PaymentRefundMapper;
import babyshop.dto.payment.CreateRefundRequest;
import babyshop.dto.payment.PaymentRefundResponse;
import babyshop.payment.PaymentProviderFactory;
import babyshop.payment.dto.ProviderRefundRequest;
import babyshop.payment.dto.ProviderRefundResult;
import babyshop.payment.dto.RefundInitializationContext;
import lombok.RequiredArgsConstructor;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import babyshop.enums.PaymentProviderType;
@Service
@RequiredArgsConstructor
public class PaymentRefundTransactionService {

    private final NotificationEventService notificationEventService;
    // ==========================================
    // CONSTANTS
    // ==========================================
    private static final List<PaymentRefundStatus>
            PENDING_STATUSES = List.of(
                PaymentRefundStatus.PENDING,
                PaymentRefundStatus.PROCESSING,
                PaymentRefundStatus.REQUIRES_REVIEW
            );
    // ==========================================
    // DEPENDENCIES
    // ==========================================
    private final PaymentRepository paymentRepository;
    private final PaymentRefundRepository refundRepository;
    private final PaymentTransactionRepository
            transactionRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final PaymentNumberService numberService;
    private final PaymentIdempotencyService
            idempotencyService;
    private final PaymentTransactionService
            transactionService;
    private final PaymentProviderFactory providerFactory;
    private final PaymentRefundMapper refundMapper;
    private final EntityManager entityManager;
    // ==========================================
    // PREPARE REFUND
    // ==========================================
    @Transactional
    public RefundInitializationContext prepareRefund(
            Long adminId,
            Long paymentId,
            String idempotencyKey,
            CreateRefundRequest request
    ) {
        User admin = validateAdmin(adminId);
        String key =
                idempotencyService.validateKey(
                    idempotencyKey
                );
        Payment existingPayment =
                paymentRepository.findById(paymentId)
                    .orElseThrow(this::paymentNotFound);
        Long orderId =
                existingPayment.getOrder().getId();
        Order order = lockOrder(orderId);
        Payment payment = lockPayment(paymentId);
        entityManager.refresh(
        	    payment,
        	    LockModeType.PESSIMISTIC_WRITE
        	);
        PaymentRefund existingRefund =
                refundRepository
                    .findByPaymentIdAndIdempotencyKey(
                        paymentId,
                        key
                    )
                    .orElse(null);
        if (existingRefund != null) {
            existingRefund = lockRefund(
                    existingRefund.getId()
            );
            entityManager.refresh(
                    existingRefund,
                    LockModeType.PESSIMISTIC_WRITE
            );
            validateExistingRefund(
                    existingRefund,
                    request
            );
            // MOCK REFUND RECOVERY
            if (payment.getProvider()
                    == PaymentProviderType.MOCK
                    && (existingRefund.getStatus()
                            == PaymentRefundStatus.REQUIRES_REVIEW
                        || existingRefund.getStatus()
                            == PaymentRefundStatus.PROCESSING)) {
                return prepareMockRefundRetry(
                        order,
                        payment,
                        existingRefund
                );
            }
            // STANDARD IDEMPOTENT RESPONSE
            return new RefundInitializationContext(
                    existingRefund.getId(),
                    paymentId,
                    orderId,
                    null,
                    payment.getProvider(),
                    false,
                    null,
                    refundMapper.toResponse(existingRefund)
            );
        }
        validateRefundRequest(request);
        if (!payment.isRefundable()) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "PAYMENT_NOT_REFUNDABLE",
                "Odeme iade edilebilir degil"
            );
        }
        // Siparisle iliskili olmayan gecikmeli
        // tahsilatlar da iade edilebilir.
        BigDecimal pendingAmount =
                getPendingRefundAmount(paymentId);
        BigDecimal availableAmount =
                payment.getAmount()
                    .subtract(payment.getRefundedAmount())
                    .subtract(pendingAmount);
        if (request.amount().compareTo(
                availableAmount) > 0) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "REFUND_AMOUNT_EXCEEDED",
                "Iade tutari kalan tutari asiyor"
            );
        }
        providerFactory.getProvider(
                payment.getProvider()
        );
        PaymentRefund refund =
                new PaymentRefund();
        refund.setPayment(payment);
        refund.setRequestedBy(admin);
        refund.setRefundNumber(
                numberService.generateRefundNumber()
        );
        refund.setIdempotencyKey(key);
        refund.setAmount(request.amount());
        refund.setCurrency(payment.getCurrency());
        refund.setReason(request.reason().trim());
        refund.setStatus(
                PaymentRefundStatus.PROCESSING
        );
        PaymentRefund savedRefund =
                refundRepository.saveAndFlush(refund);
        payment.setStatus(
                PaymentAttemptStatus.REFUND_PENDING
        );
        payment.setCheckoutUrl(null);
        paymentRepository.save(payment);
        PaymentTransaction transaction =
                transactionService.createTransaction(
                    payment,
                    PaymentTransactionType.REFUND,
                    savedRefund.getAmount(),
                    "Para iadesi baslatiliyor"
                );
        ProviderRefundRequest providerRequest =
                new ProviderRefundRequest(
                    savedRefund.getRefundNumber(),
                    payment.getPaymentNumber(),
                    payment.getProviderPaymentId(),
                    savedRefund.getAmount(),
                    savedRefund.getCurrency(),
                    savedRefund.getReason()
                );
        return new RefundInitializationContext(
            savedRefund.getId(),
            paymentId,
            orderId,
            transaction.getId(),
            payment.getProvider(),
            true,
            providerRequest,
            null
        );
    }
    // ==========================================
    // COMPLETE REFUND
    // ==========================================
 // ==========================================
 // PREPARE MOCK REFUND RETRY
 // ==========================================
 private RefundInitializationContext prepareMockRefundRetry(
         Order order,
         Payment payment,
         PaymentRefund refund
 ) {
     // PROVIDER VALIDATION
     if (payment.getProvider()
             != PaymentProviderType.MOCK) {
         throw new ApiException(
                 HttpStatus.CONFLICT,
                 "REFUND_RETRY_NOT_SUPPORTED",
                 "Odeme saglayicisi tekrar denemeyi desteklemiyor"
         );
     }
     providerFactory.getProvider(
             payment.getProvider()
     );
     // REFUND STATUS VALIDATION
     if (refund.getStatus()
             != PaymentRefundStatus.REQUIRES_REVIEW
             && refund.getStatus()
                 != PaymentRefundStatus.PROCESSING) {
         throw new ApiException(
                 HttpStatus.CONFLICT,
                 "INVALID_REFUND_RETRY_STATUS",
                 "Para iadesi tekrar denenebilir durumda degil"
         );
     }
     // ORIGINAL PAYMENT VALIDATION
     if (payment.getStatus()
             != PaymentAttemptStatus.REFUND_PENDING
             || payment.getProviderPaymentId() == null
             || payment.getProviderPaymentId().isBlank()) {
         throw new ApiException(
                 HttpStatus.CONFLICT,
                 "INVALID_REFUND_PAYMENT",
                 "Para iadesine ait odeme bilgileri gecersiz"
         );
     }
     // AMOUNT VALIDATION
     BigDecimal pendingAmount =
             getPendingRefundAmount(
                     payment.getId()
             );
     BigDecimal otherPendingAmount =
             pendingAmount.subtract(
                     refund.getAmount()
             );
     if (otherPendingAmount.signum() < 0) {
         throw new ApiException(
                 HttpStatus.CONFLICT,
                 "REFUND_AMOUNT_MISMATCH",
                 "Bekleyen iade tutarlari tutarsiz"
         );
     }
     BigDecimal availableAmount =
             payment.getAmount()
                 .subtract(
                     payment.getRefundedAmount()
                 )
                 .subtract(
                     otherPendingAmount
                 );
     if (refund.getAmount().compareTo(
             availableAmount) > 0) {
         throw new ApiException(
                 HttpStatus.CONFLICT,
                 "REFUND_AMOUNT_EXCEEDED",
                 "Iade tutari kalan tutari asiyor"
         );
     }
     // REUSE EXISTING REFUND
     refund.setStatus(
             PaymentRefundStatus.PROCESSING
     );
     refund.setFailureCode(null);
     refund.setFailureMessage(null);
     refundRepository.saveAndFlush(refund);
     // KEEP PAYMENT IN REFUND PENDING
     payment.setStatus(
             PaymentAttemptStatus.REFUND_PENDING
     );
     payment.setCheckoutUrl(null);
     paymentRepository.saveAndFlush(payment);
     // CREATE NEW TRANSACTION ATTEMPT
     PaymentTransaction transaction =
             transactionService.createTransaction(
                     payment,
                     PaymentTransactionType.REFUND,
                     refund.getAmount(),
                     "Belirsiz MOCK para iadesi tekrar deneniyor"
             );
     // REUSE ORIGINAL PROVIDER REFUND NUMBER
     ProviderRefundRequest providerRequest =
             new ProviderRefundRequest(
                     refund.getRefundNumber(),
                     payment.getPaymentNumber(),
                     payment.getProviderPaymentId(),
                     refund.getAmount(),
                     refund.getCurrency(),
                     refund.getReason()
             );
     return new RefundInitializationContext(
             refund.getId(),
             payment.getId(),
             order.getId(),
             transaction.getId(),
             payment.getProvider(),
             true,
             providerRequest,
             null
     );
 }
    @Transactional
    public PaymentRefundResponse completeRefund(
            RefundInitializationContext context,
            ProviderRefundResult result
    ) {
        Order order = lockOrder(context.orderId());
        Payment payment =
                lockPayment(context.paymentId());
        PaymentRefund refund =
                lockRefund(context.refundId());
        PaymentTransaction transaction =
                findTransaction(context);
        if (refund.getStatus()
                == PaymentRefundStatus.SUCCEEDED
                || refund.getStatus()
                    == PaymentRefundStatus.FAILED
                || refund.getStatus()
                    == PaymentRefundStatus.CANCELLED) {
            return refundMapper.toResponse(refund);
        }
        if (result == null
                || result.status() == null
                || !Objects.equals(
                    refund.getRefundNumber(),
                    result.refundNumber()
                )) {
            markReview(
                refund,
                transaction,
                "INVALID_REFUND_RESPONSE"
            );
        } else {
            switch (result.status()) {
                case SUCCEEDED -> handleSuccess(
                    payment,
                    refund,
                    transaction,
                    result
                );
                case FAILED -> handleFailure(
                    refund,
                    transaction
                );
                case PENDING -> {
                    refund.setStatus(
                        PaymentRefundStatus.PROCESSING
                    );
                    transactionService.markUnknown(
                        transaction,
                        "REFUND_PENDING",
                        "Iade sonucu bekleniyor"
                    );
                }
                case UNKNOWN -> markReview(
                    refund,
                    transaction,
                    "REFUND_RESULT_UNKNOWN"
                );
            }
        }
        refundRepository.saveAndFlush(refund);
        if (refund.getStatus() == PaymentRefundStatus.SUCCEEDED) {
            notificationEventService.paymentRefunded(payment, refund.getId(), refund.getAmount());
        }
        synchronizePaymentStatus(payment);
        synchronizeOrderPaymentStatus(
                order,
                payment
        );
        return refundMapper.toResponse(refund);
    }
    // ==========================================
    // SUCCESSFUL REFUND
    // ==========================================
    private void handleSuccess(
            Payment payment,
            PaymentRefund refund,
            PaymentTransaction transaction,
            ProviderRefundResult result
    ) {
        boolean validResult =
                result.refundedAmount() != null
                && refund.getAmount().compareTo(
                    result.refundedAmount()) == 0
                && Objects.equals(
                    refund.getCurrency(),
                    result.currency()
                )
                && result.providerRefundId() != null
                && !result.providerRefundId().isBlank()
                && result.providerRefundId().length() <= 255
                && result.completedAt() != null
                && !result.completedAt().isAfter(
                    Instant.now().plusSeconds(60)
                );
        if (!validResult) {
            markReview(
                refund,
                transaction,
                "REFUND_VERIFICATION_MISMATCH"
            );
            return;
        }
        BigDecimal newRefundedAmount =
                payment.getRefundedAmount()
                    .add(refund.getAmount());
        if (newRefundedAmount.compareTo(
                payment.getAmount()) > 0) {
            markReview(
                refund,
                transaction,
                "REFUND_TOTAL_MISMATCH"
            );
            return;
        }
        refund.setProviderRefundId(
                result.providerRefundId()
        );
        refund.setStatus(
                PaymentRefundStatus.SUCCEEDED
        );
        refund.setCompletedAt(
                result.completedAt()
        );
        refund.setFailureCode(null);
        refund.setFailureMessage(null);
        payment.setRefundedAmount(
                newRefundedAmount
        );
        transactionService.markSucceeded(
            transaction,
            result.providerRefundId()
        );
    }
    // ==========================================
    // FAILED REFUND
    // ==========================================
    private void handleFailure(
            PaymentRefund refund,
            PaymentTransaction transaction
    ) {
        refund.setStatus(
                PaymentRefundStatus.FAILED
        );
        refund.setFailureCode(
                "PROVIDER_REFUND_FAILED"
        );
        refund.setFailureMessage(
                "Para iadesi tamamlanamadi"
        );
        transactionService.markFailed(
            transaction,
            refund.getFailureCode(),
            refund.getFailureMessage()
        );
    }
    // ==========================================
    // UNKNOWN REFUND
    // ==========================================
    @Transactional
    public PaymentRefundResponse markRefundUnknown(
            RefundInitializationContext context
    ) {
        lockOrder(context.orderId());
        Payment payment =
                lockPayment(context.paymentId());
        PaymentRefund refund =
                lockRefund(context.refundId());
        if (refund.isPending()) {
            PaymentTransaction transaction =
                    findTransaction(context);
            markReview(
                refund,
                transaction,
                "REFUND_CONNECTION_UNKNOWN"
            );
            refundRepository.saveAndFlush(refund);
            synchronizePaymentStatus(payment);
        }
        return refundMapper.toResponse(refund);
    }
    // ==========================================
    // REQUIRES REVIEW
    // ==========================================
    private void markReview(
            PaymentRefund refund,
            PaymentTransaction transaction,
            String code
    ) {
        refund.setStatus(
                PaymentRefundStatus.REQUIRES_REVIEW
        );
        refund.setFailureCode(code);
        refund.setFailureMessage(
                "Para iadesi sonucu dogrulanmali"
        );
        transactionService.markUnknown(
            transaction,
            code,
            refund.getFailureMessage()
        );
    }
    // ==========================================
    // SYNCHRONIZE PAYMENT STATUS
    // ==========================================
    private void synchronizePaymentStatus(
            Payment payment
    ) {
        boolean pendingRefundExists =
                refundRepository
                    .existsByPaymentIdAndStatusIn(
                        payment.getId(),
                        PENDING_STATUSES
                    );
        if (pendingRefundExists) {
            payment.setStatus(
                PaymentAttemptStatus.REFUND_PENDING
            );
        } else if (payment.getRefundedAmount()
                .compareTo(payment.getAmount()) == 0) {
            payment.setStatus(
                PaymentAttemptStatus.REFUNDED
            );
        } else if (payment.getRefundedAmount()
                .signum() > 0) {
            payment.setStatus(
                PaymentAttemptStatus.PARTIALLY_REFUNDED
            );
        } else if ("CAPTURED_PAYMENT_REQUIRES_REVIEW"
                .equals(payment.getFailureCode())) {
            payment.setStatus(
                PaymentAttemptStatus.REQUIRES_REVIEW
            );
        } else {
            payment.setStatus(
                PaymentAttemptStatus.SUCCEEDED
            );
        }
        paymentRepository.saveAndFlush(payment);
    }
    // ==========================================
    // SYNCHRONIZE ORDER PAYMENT STATUS
    // ==========================================
    private void synchronizeOrderPaymentStatus(
            Order order,
            Payment payment
    ) {
        // Gecikmeli veya fazladan tahsilatin iadesi,
        // siparisin asil odeme durumunu degistirmemeli.
        if (order.getPaidAt() == null
                || "CAPTURED_PAYMENT_REQUIRES_REVIEW"
                    .equals(payment.getFailureCode())) {
            return;
        }
        if (order.getPaymentStatus()
                != PaymentStatus.PAID
                && order.getPaymentStatus()
                    != PaymentStatus.REFUND_PENDING
                && order.getPaymentStatus()
                    != PaymentStatus.PARTIALLY_REFUNDED
                && order.getPaymentStatus()
                    != PaymentStatus.REFUNDED) {
            return;
        }
        if (payment.getRefundedAmount()
                .compareTo(payment.getAmount()) == 0) {
            order.setPaymentStatus(
                PaymentStatus.REFUNDED
            );
        } else if (payment.getRefundedAmount()
                .signum() > 0) {
            order.setPaymentStatus(
                PaymentStatus.PARTIALLY_REFUNDED
            );
        }
        orderRepository.save(order);
    }
    // ==========================================
    // PENDING REFUND AMOUNT
    // ==========================================
    private BigDecimal getPendingRefundAmount(
            Long paymentId
    ) {
        BigDecimal amount =
                refundRepository
                    .sumAmountByPaymentIdAndStatuses(
                        paymentId,
                        PENDING_STATUSES
                    );
        return amount == null
                ? BigDecimal.ZERO
                : amount;
    }
    // ==========================================
    // VALIDATE REFUND REQUEST
    // ==========================================
    private void validateRefundRequest(
            CreateRefundRequest request
    ) {
        if (request == null
                || request.amount() == null
                || request.amount().signum() <= 0
                || request.amount().scale() > 2
                || request.amount().compareTo(
                    new BigDecimal("999999999999.99")) > 0
                || request.reason() == null
                || request.reason().isBlank()
                || request.reason().length() > 500) {
            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "INVALID_REFUND_REQUEST",
                "Gecersiz iade bilgileri"
            );
        }
    }
    // ==========================================
    // VALIDATE IDEMPOTENCY
    // ==========================================
    private void validateExistingRefund(
            PaymentRefund refund,
            CreateRefundRequest request
    ) {
        validateRefundRequest(request);
        if (refund.getAmount().compareTo(
                request.amount()) != 0
                || !Objects.equals(
                    refund.getReason(),
                    request.reason().trim()
                )) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "REFUND_IDEMPOTENCY_CONFLICT",
                "Ayni anahtar farkli iade bilgileriyle kullanilamaz"
            );
        }
    }
    // ==========================================
    // ADMIN VALIDATION
    // ==========================================
    private User validateAdmin(Long adminId) {
        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> new ApiException(
                    HttpStatus.UNAUTHORIZED,
                    "USER_NOT_FOUND",
                    "Kullanici bulunamadi"
                ));
        if (!admin.isActive()
                || admin.getRole() != UserRole.ADMIN) {
            throw new ApiException(
                HttpStatus.FORBIDDEN,
                "REFUND_ACCESS_DENIED",
                "Para iadesi icin yetkiniz yok"
            );
        }
        return admin;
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
    private PaymentRefund lockRefund(Long refundId) {
        return refundRepository
                .findByIdForUpdate(refundId)
                .orElseThrow(() -> new ApiException(
                    HttpStatus.NOT_FOUND,
                    "REFUND_NOT_FOUND",
                    "Iade bulunamadi"
                ));
    }
    private PaymentTransaction findTransaction(
            RefundInitializationContext context
    ) {
        return transactionRepository
                .findByIdAndPaymentId(
                    context.transactionId(),
                    context.paymentId()
                )
                .orElseThrow(() ->
                    new IllegalStateException(
                        "Refund transaction not found"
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
