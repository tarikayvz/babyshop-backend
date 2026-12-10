package babyshop.service;

import java.math.BigDecimal;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.entity.Payment;
import babyshop.entity.PaymentTransaction;

import babyshop.enums.PaymentTransactionType;
import babyshop.enums.PaymentTransactionStatus;

import babyshop.repository.PaymentTransactionRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PaymentTransactionService {

    private final PaymentTransactionRepository
            transactionRepository;

    @Transactional(propagation = Propagation.MANDATORY)
    public PaymentTransaction createTransaction(

            Payment payment,

            PaymentTransactionType type,

            BigDecimal amount,

            String description

    ) {

        PaymentTransaction transaction =
                new PaymentTransaction();

        transaction.setPayment(payment);

        transaction.setTransactionType(type);

        transaction.setStatus(
                PaymentTransactionStatus.PENDING
        );

        transaction.setAmount(amount);

        transaction.setCurrency(payment.getCurrency());

        transaction.setDescription(
                limit(description, 500)
        );

        return transactionRepository.save(transaction);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void markSucceeded(

            PaymentTransaction transaction,

            String providerTransactionId

    ) {

        transaction.setStatus(
                PaymentTransactionStatus.SUCCEEDED
        );

        transaction.setProviderTransactionId(
                limit(providerTransactionId, 255)
        );

        transaction.setErrorCode(null);

        transaction.setErrorMessage(null);

        transactionRepository.save(transaction);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void markFailed(

            PaymentTransaction transaction,

            String errorCode,

            String errorMessage

    ) {

        transaction.setStatus(
                PaymentTransactionStatus.FAILED
        );

        transaction.setErrorCode(
                limit(errorCode, 100)
        );

        transaction.setErrorMessage(
                limit(errorMessage, 500)
        );

        transactionRepository.save(transaction);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void markUnknown(

            PaymentTransaction transaction,

            String errorCode,

            String errorMessage

    ) {

        transaction.setStatus(
                PaymentTransactionStatus.UNKNOWN
        );

        transaction.setErrorCode(
                limit(errorCode, 100)
        );

        transaction.setErrorMessage(
                limit(errorMessage, 500)
        );

        transactionRepository.save(transaction);
    }

    private String limit(String value, int maxLength) {

        if (value == null) {

            return null;
        }

        return value.length() <= maxLength

                ? value

                : value.substring(0, maxLength);
    }
}