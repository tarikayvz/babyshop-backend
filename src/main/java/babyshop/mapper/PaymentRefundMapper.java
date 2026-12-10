package babyshop.mapper;

import org.springframework.stereotype.Component;

import babyshop.entity.PaymentRefund;

import babyshop.dto.payment.PaymentRefundResponse;
import babyshop.dto.payment.CustomerRefundResponse;

@Component
public class PaymentRefundMapper {

    // ==========================================
    // ADMIN RESPONSE
    // ==========================================

    public PaymentRefundResponse toResponse(
            PaymentRefund refund
    ) {

        Long requestedBy = refund.getRequestedBy() != null

                ? refund.getRequestedBy().getId()

                : null;

        return new PaymentRefundResponse(

                refund.getId(),

                refund.getPayment().getId(),

                requestedBy,

                refund.getRefundNumber(),

                refund.getProviderRefundId(),

                refund.getAmount(),

                refund.getCurrency(),

                refund.getStatus(),

                refund.getReason(),

                refund.getFailureCode(),

                refund.getFailureMessage(),

                refund.getCompletedAt(),

                refund.getCreatedAt(),

                refund.getUpdatedAt()
        );
    }

    // ==========================================
    // CUSTOMER RESPONSE
    // ==========================================

    public CustomerRefundResponse toCustomerResponse(
            PaymentRefund refund
    ) {

        return new CustomerRefundResponse(

                refund.getId(),

                refund.getPayment().getId(),

                refund.getRefundNumber(),

                refund.getAmount(),

                refund.getCurrency(),

                refund.getStatus(),

                refund.getCompletedAt(),

                refund.getCreatedAt()
        );
    }
}