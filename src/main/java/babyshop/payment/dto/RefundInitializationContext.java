package babyshop.payment.dto;

import babyshop.enums.PaymentProviderType;
import babyshop.dto.payment.PaymentRefundResponse;

public record RefundInitializationContext(

        Long refundId,

        Long paymentId,

        Long orderId,

        Long transactionId,

        PaymentProviderType provider,

        boolean providerCallRequired,

        ProviderRefundRequest providerRequest,

        PaymentRefundResponse existingResponse

) {
}