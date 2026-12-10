package babyshop.service;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.payment.CreateRefundRequest;
import babyshop.dto.payment.PaymentRefundResponse;

import babyshop.payment.PaymentProvider;
import babyshop.payment.PaymentProviderFactory;

import babyshop.payment.dto.ProviderRefundResult;
import babyshop.payment.dto.RefundInitializationContext;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentRefundService {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final PaymentRefundTransactionService
            refundTransactionService;

    private final PaymentProviderFactory
            providerFactory;

    // ==========================================
    // CREATE OR RECOVER REFUND
    // ==========================================

    @Transactional(propagation = Propagation.NEVER)
    public PaymentRefundResponse createRefund(

            Long adminId,

            Long paymentId,

            String idempotencyKey,

            CreateRefundRequest request

    ) {

        // TRANSACTION 1:
        // CREATE OR PREPARE EXISTING REFUND

        RefundInitializationContext context =
                refundTransactionService.prepareRefund(

                    adminId,

                    paymentId,

                    idempotencyKey,

                    request
                );

        // IDEMPOTENT RESPONSE

        if (!context.providerCallRequired()) {

            log.debug(

                "Existing refund response returned. "
                + "refundId={}, paymentId={}",

                context.refundId(),

                context.paymentId()
            );

            return context.existingResponse();
        }

        return executeProviderRefund(context);
    }

    // ==========================================
    // EXECUTE PROVIDER REFUND
    // ==========================================

    private PaymentRefundResponse executeProviderRefund(
            RefundInitializationContext context
    ) {

        log.info(

            "Executing provider refund. "
            + "refundId={}, paymentId={}, provider={}",

            context.refundId(),

            context.paymentId(),

            context.provider()
        );

        ProviderRefundResult result;

        try {

            PaymentProvider provider =
                    providerFactory.getProvider(
                            context.provider()
                    );

            result = provider.refund(
                    context.providerRequest()
            );

        } catch (RuntimeException exception) {

            log.warn(

                "Refund provider result unknown. "
                + "refundId={}, provider={}, exceptionType={}",

                context.refundId(),

                context.provider(),

                exception.getClass().getSimpleName()
            );

            return refundTransactionService
                    .markRefundUnknown(context);
        }

        // TRANSACTION 2:
        // VERIFY AND PERSIST PROVIDER RESULT

        try {

            PaymentRefundResponse response =
                    refundTransactionService.completeRefund(

                        context,

                        result
                    );

            log.info(

                "Refund processing completed. "
                + "refundId={}, paymentId={}",

                context.refundId(),

                context.paymentId()
            );

            return response;

        } catch (RuntimeException exception) {

            log.error(

                "Refund result could not be persisted. "
                + "refundId={}, paymentId={}, exceptionType={}",

                context.refundId(),

                context.paymentId(),

                exception.getClass().getSimpleName()
            );

            return refundTransactionService
                    .markRefundUnknown(context);
        }
    }
}