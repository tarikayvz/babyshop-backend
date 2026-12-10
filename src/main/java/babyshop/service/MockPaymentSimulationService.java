package babyshop.service;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import org.springframework.context.annotation.Profile;

import org.springframework.http.HttpStatus;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.payment.PaymentResponse;

import babyshop.enums.PaymentProviderType;

import babyshop.exception.ApiException;

import babyshop.payment.provider.MockPaymentProvider;

import babyshop.repository.PaymentRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Profile("dev & !prod & !production")
@ConditionalOnProperty(
    prefix = "app.payment.mock",
    name = "enabled",
    havingValue = "true"
)
public class MockPaymentSimulationService {

    private final MockPaymentProvider mockProvider;

    private final PaymentRepository paymentRepository;

    private final PaymentVerificationService
            verificationService;

    @Transactional(propagation = Propagation.NEVER)
    public PaymentResponse simulatePayment(

            Long paymentId,

            boolean success

    ) {

        String paymentNumber = paymentRepository

                .findById(paymentId)

                .map(payment -> {

                    if (payment.getProvider()
                            != PaymentProviderType.MOCK) {

                        throw new ApiException(

                            HttpStatus.CONFLICT,

                            "INVALID_MOCK_PAYMENT",

                            "Bu odeme mock odeme degil"
                        );
                    }

                    return payment.getPaymentNumber();
                })

                .orElseThrow(() -> new ApiException(

                    HttpStatus.NOT_FOUND,

                    "PAYMENT_NOT_FOUND",

                    "Odeme bulunamadi"
                ));

        if (success) {

            mockProvider.simulateSuccess(
                paymentNumber
            );

        } else {

            mockProvider.simulateFailure(
                paymentNumber
            );
        }

        return verificationService.verifyPayment(
                paymentId
        );
    }
}