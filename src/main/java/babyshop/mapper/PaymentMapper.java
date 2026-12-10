package babyshop.mapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Component;

import babyshop.entity.Payment;
import babyshop.entity.PaymentRefund;
import babyshop.entity.PaymentTransaction;

import babyshop.enums.PaymentAttemptStatus;

import babyshop.dto.payment.InitializePaymentResponse;
import babyshop.dto.payment.PaymentResponse;
import babyshop.dto.payment.AdminPaymentResponse;
import babyshop.dto.payment.PaymentRefundResponse;
import babyshop.dto.payment.PaymentTransactionResponse;

import lombok.RequiredArgsConstructor;

import babyshop.dto.payment.AdminPaymentSummaryResponse;

@Component
@RequiredArgsConstructor
public class PaymentMapper {

    private final PaymentTransactionMapper transactionMapper;

    private final PaymentRefundMapper refundMapper;

    // ==========================================
    // INITIALIZE RESPONSE
    // ==========================================

    public InitializePaymentResponse toInitializeResponse(

            Payment payment,

            String checkoutUrl

    ) {

        return new InitializePaymentResponse(

                payment.getId(),

                payment.getOrder().getId(),

                payment.getPaymentNumber(),

                payment.getProvider(),

                payment.getStatus(),

                payment.getAmount(),

                payment.getCurrency(),

                checkoutUrl,

                payment.getExpiresAt()
        );
    }

    // ==========================================
    // CUSTOMER RESPONSE
    // ==========================================

    public PaymentResponse toResponse(
            Payment payment
    ) {

        return new PaymentResponse(

                payment.getId(),

                payment.getOrder().getId(),

                payment.getOrder().getOrderNumber(),

                payment.getPaymentNumber(),

                payment.getProvider(),

                payment.getStatus(),

                payment.getAmount(),

                payment.getRefundedAmount(),

                calculateNetAmount(payment),

                payment.getCurrency(),

                isExpired(payment),

                payment.getExpiresAt(),

                payment.getPaidAt(),

                payment.getCreatedAt(),

                payment.getUpdatedAt()
        );
    }

    // ==========================================
    // ADMIN RESPONSE
    // ==========================================

    public AdminPaymentResponse toAdminResponse(

            Payment payment,

            List<PaymentTransaction> transactions,

            List<PaymentRefund> refunds

    ) {

        List<PaymentTransactionResponse> transactionResponses =

                transactions.stream()

                        .map(transactionMapper::toResponse)

                        .toList();

        List<PaymentRefundResponse> refundResponses =

                refunds.stream()

                        .map(refundMapper::toResponse)

                        .toList();

        BigDecimal pendingRefundAmount =

                calculatePendingRefundAmount(refunds);

        BigDecimal refundableAmount =

                calculateRefundableAmount(

                        payment,

                        pendingRefundAmount
                );

        boolean refundable =

                payment.isRefundable()

                && refundableAmount.signum() > 0;

        return new AdminPaymentResponse(

                payment.getId(),

                payment.getOrder().getId(),

                payment.getOrder().getOrderNumber(),

                payment.getOrder().getUser().getId(),

                payment.getOrder().getCustomerEmail(),

                payment.getPaymentNumber(),

                payment.getProvider(),

                payment.getProviderPaymentId(),

                payment.getStatus(),

                payment.getAmount(),

                payment.getRefundedAmount(),

                pendingRefundAmount,

                refundableAmount,

                calculateNetAmount(payment),

                payment.getCurrency(),

                payment.getFailureCode(),

                payment.getFailureMessage(),

                isExpired(payment),

                refundable,

                transactionResponses,

                refundResponses,

                payment.getExpiresAt(),

                payment.getPaidAt(),

                payment.getCreatedAt(),

                payment.getUpdatedAt()
        );
    }

    // ==========================================
    // NET AMOUNT
    // ==========================================

    private BigDecimal calculateNetAmount(
            Payment payment
    ) {

        if (payment.getPaidAt() == null) {

            return BigDecimal.ZERO.setScale(2);
        }

        return payment.getAmount()

                .subtract(payment.getRefundedAmount());
    }

    // ==========================================
    // PENDING REFUND AMOUNT
    // ==========================================

    private BigDecimal calculatePendingRefundAmount(
            List<PaymentRefund> refunds
    ) {

        return refunds.stream()

                .filter(PaymentRefund::isPending)

                .map(PaymentRefund::getAmount)

                .reduce(

                        BigDecimal.ZERO.setScale(2),

                        BigDecimal::add
                );
    }

    // ==========================================
    // REFUNDABLE AMOUNT
    // ==========================================

    private BigDecimal calculateRefundableAmount(

            Payment payment,

            BigDecimal pendingRefundAmount

    ) {

        if (payment.getPaidAt() == null) {

            return BigDecimal.ZERO.setScale(2);
        }

        return payment.getAmount()

                .subtract(payment.getRefundedAmount())

                .subtract(pendingRefundAmount)

                .max(BigDecimal.ZERO.setScale(2));
    }

    // ==========================================
    // EXPIRATION
    // ==========================================

    private boolean isExpired(
            Payment payment
    ) {

        if (payment.getStatus()
                == PaymentAttemptStatus.EXPIRED) {

            return true;
        }

        boolean waitingForPayment =

                payment.getStatus()
                    == PaymentAttemptStatus.PENDING

                || payment.getStatus()
                    == PaymentAttemptStatus.PROCESSING;

        return waitingForPayment

                && payment.getExpiresAt() != null

                && !Instant.now().isBefore(
                        payment.getExpiresAt()
                );
    }
    public AdminPaymentSummaryResponse toAdminSummaryResponse(
            Payment payment
    ) {

        return new AdminPaymentSummaryResponse(

            payment.getId(),

            payment.getOrder().getId(),

            payment.getOrder().getOrderNumber(),

            payment.getOrder().getUser().getId(),

            payment.getOrder().getCustomerEmail(),

            payment.getPaymentNumber(),

            payment.getProvider(),

            payment.getStatus(),

            payment.getAmount(),

            payment.getRefundedAmount(),

            payment.getCurrency(),

            payment.getPaidAt(),

            payment.getCreatedAt(),

            payment.getUpdatedAt()
        );
    }
}