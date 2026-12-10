package babyshop.service;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.payment.InitializePaymentRequest;
import babyshop.dto.payment.InitializePaymentResponse;

import babyshop.payment.PaymentProvider;
import babyshop.payment.PaymentProviderFactory;

import babyshop.payment.dto.PaymentInitializationContext;
import babyshop.payment.dto.ProviderInitializeResult;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final PaymentInitializationTransactionService
            initializationTransactionService;

    private final PaymentProviderFactory providerFactory;

    // ==========================================
    // INITIALIZE PAYMENT
    // ==========================================

    @Transactional(propagation = Propagation.NEVER)
    public InitializePaymentResponse initializePayment(

            Long userId,

            String idempotencyKey,

            InitializePaymentRequest request

    ) {

        // TRANSACTION 1

        PaymentInitializationContext context =
                initializationTransactionService.preparePayment(

                    userId,

                    request.orderId(),

                    idempotencyKey
                );

        // IDEMPOTENT RESPONSE

        if (!context.providerCallRequired()) {

            return context.existingResponse();
        }

        // EXTERNAL PROVIDER CALL

        ProviderInitializeResult result;

        try {

            PaymentProvider provider =
                    providerFactory.getProvider(
                        context.provider()
                    );

            result = provider.initialize(
                    context.providerRequest()
            );

        } catch (RuntimeException exception) {

            log.warn(

                "Payment initialization result unknown. "
                + "paymentId={}, exceptionType={}",

                context.paymentId(),

                exception.getClass().getSimpleName()
            );

            return initializationTransactionService

                    .markInitializationUnknown(context);
        }

        // TRANSACTION 2

        return initializationTransactionService

                .completeInitialization(

                    context,

                    result
                );
    }
}