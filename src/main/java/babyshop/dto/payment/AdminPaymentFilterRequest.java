package babyshop.dto.payment;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;

import babyshop.enums.PaymentAttemptStatus;
import babyshop.enums.PaymentProviderType;

public record AdminPaymentFilterRequest(

        @Positive
        Long orderId,

        @Positive
        Long customerId,

        PaymentProviderType provider,

        PaymentAttemptStatus status,

        @Min(0)
        Integer page,

        @Min(1)
        @Max(100)
        Integer size

) {

    public AdminPaymentFilterRequest {

        page = page == null ? 0 : page;

        size = size == null ? 20 : size;
    }
}