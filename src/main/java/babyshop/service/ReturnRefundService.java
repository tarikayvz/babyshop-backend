package babyshop.service;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.returns.AdminReturnResponse;
import babyshop.dto.returns.ReturnRefundContext;

import babyshop.dto.payment.CreateRefundRequest;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReturnRefundService {

    private final ReturnRefundTransactionService
            transactionService;

    private final PaymentRefundService
            paymentRefundService;

    private final ReturnQueryService
            queryService;

    // ==========================================
    // PROCESS RETURN REFUND
    // ==========================================

    @Transactional(propagation = Propagation.NEVER)
    public AdminReturnResponse processRefund(

            Long adminId,

            Long returnId) {

        ReturnRefundContext context =
                transactionService.prepareRefund(

                        adminId,

                        returnId
                );

        if (context.alreadyCompleted()) {

            return queryService.getAuthorizedAdminReturn(

                    adminId,

                    returnId
            );
        }

        CreateRefundRequest refundRequest =
                new CreateRefundRequest(

                        context.amount(),

                        context.reason()
                );

        paymentRefundService.createRefund(

                adminId,

                context.paymentId(),

                context.idempotencyKey(),

                refundRequest
        );

        return transactionService.synchronizeRefund(

                adminId,

                returnId
        );
    }

    // ==========================================
    // SYNCHRONIZE EXISTING REFUND
    // ==========================================

    @Transactional(propagation = Propagation.NEVER)
    public AdminReturnResponse synchronizeRefund(

            Long adminId,

            Long returnId) {

        return transactionService.synchronizeRefund(

                adminId,

                returnId
        );
    }
}