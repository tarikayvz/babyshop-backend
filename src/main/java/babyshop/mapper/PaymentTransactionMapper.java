package babyshop.mapper;

import org.springframework.stereotype.Component;

import babyshop.entity.PaymentTransaction;

import babyshop.dto.payment.PaymentTransactionResponse;

@Component
public class PaymentTransactionMapper {

    public PaymentTransactionResponse toResponse(
            PaymentTransaction transaction
    ) {

        return new PaymentTransactionResponse(

                transaction.getId(),

                transaction.getPayment().getId(),

                transaction.getTransactionType(),

                transaction.getStatus(),

                transaction.getAmount(),

                transaction.getCurrency(),

                transaction.getProviderTransactionId(),

                transaction.getErrorCode(),

                transaction.getErrorMessage(),

                transaction.getDescription(),

                transaction.getCreatedAt(),

                transaction.getUpdatedAt()
        );
    }
}