package babyshop.service;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.payment.PaymentResponse;

import babyshop.payment.PaymentProvider;
import babyshop.payment.PaymentProviderFactory;

import babyshop.payment.dto.PaymentVerificationContext;
import babyshop.payment.dto.ProviderVerifyResult;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentVerificationService {

    private final PaymentVerificationTransactionService
            verificationTransactionService;

    private final PaymentProviderFactory providerFactory;

    @Transactional(propagation = Propagation.NEVER)
    public PaymentResponse verifyPayment(
            Long paymentId
    ) {

        // TRANSACTION 1

        PaymentVerificationContext context =
                verificationTransactionService

                    .prepareVerification(paymentId);

        // EXTERNAL PROVIDER CALL

        ProviderVerifyResult result;

        try {

            PaymentProvider provider =
                    providerFactory.getProvider(
                        context.provider()
                    );

            result = provider.verify(
                    context.providerRequest()
            );

        } catch (RuntimeException exception) {

            log.warn(

                "Payment verification unknown. "
                + "paymentId={}, exceptionType={}",

                paymentId,

                exception.getClass().getSimpleName()
            );

            return verificationTransactionService

                    .markVerificationUnknown(context);
        }

        // TRANSACTION 2

        return verificationTransactionService

                .completeVerification(

                    context,

                    result
                );
    }
}