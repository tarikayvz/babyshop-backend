package babyshop.controller;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;

import babyshop.dto.common.PageResponse;

import babyshop.dto.payment.AdminPaymentFilterRequest;
import babyshop.dto.payment.AdminPaymentSummaryResponse;
import babyshop.dto.payment.AdminPaymentResponse;
import babyshop.dto.payment.PaymentResponse;
import babyshop.dto.payment.PaymentTransactionResponse;
import babyshop.dto.payment.PaymentWebhookEventResponse;
import babyshop.dto.payment.PaymentRefundResponse;
import babyshop.dto.payment.CreateRefundRequest;

import babyshop.service.AdminPaymentService;
import babyshop.service.PaymentVerificationService;
import babyshop.service.PaymentRefundService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/payments")
@RequiredArgsConstructor
public class AdminPaymentController {

    private final AdminPaymentService adminPaymentService;

    private final PaymentVerificationService
            verificationService;

    private final PaymentRefundService
            refundService;

    // ==========================================
    // GET ALL PAYMENTS
    // ==========================================

    @GetMapping
    public PageResponse<AdminPaymentSummaryResponse>
            getPayments(

                @AuthenticationPrincipal Jwt jwt,

                @Valid @ModelAttribute
                AdminPaymentFilterRequest filter

    ) {

        return adminPaymentService.getPayments(

            Long.valueOf(jwt.getSubject()),

            filter
        );
    }

    // ==========================================
    // GET PAYMENT DETAIL
    // ==========================================

    @GetMapping("/{paymentId}")
    public AdminPaymentResponse getPayment(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long paymentId

    ) {

        return adminPaymentService.getPayment(

            Long.valueOf(jwt.getSubject()),

            paymentId
        );
    }

    // ==========================================
    // GET TRANSACTIONS
    // ==========================================

    @GetMapping("/{paymentId}/transactions")
    public PageResponse<PaymentTransactionResponse>
            getTransactions(

                @AuthenticationPrincipal Jwt jwt,

                @PathVariable Long paymentId,

                @RequestParam(defaultValue = "0")
                int page,

                @RequestParam(defaultValue = "20")
                int size

    ) {

        return adminPaymentService.getTransactions(

            Long.valueOf(jwt.getSubject()),

            paymentId,

            page,

            size
        );
    }

    // ==========================================
    // GET WEBHOOK EVENTS
    // ==========================================

    @GetMapping("/{paymentId}/webhooks")
    public PageResponse<PaymentWebhookEventResponse>
            getWebhooks(

                @AuthenticationPrincipal Jwt jwt,

                @PathVariable Long paymentId,

                @RequestParam(defaultValue = "0")
                int page,

                @RequestParam(defaultValue = "20")
                int size

    ) {

        return adminPaymentService.getWebhooks(

            Long.valueOf(jwt.getSubject()),

            paymentId,

            page,

            size
        );
    }

    // ==========================================
    // GET REFUNDS
    // ==========================================

    @GetMapping("/{paymentId}/refunds")
    public PageResponse<PaymentRefundResponse>
            getRefunds(

                @AuthenticationPrincipal Jwt jwt,

                @PathVariable Long paymentId,

                @RequestParam(defaultValue = "0")
                int page,

                @RequestParam(defaultValue = "20")
                int size

    ) {

        return adminPaymentService.getRefunds(

            Long.valueOf(jwt.getSubject()),

            paymentId,

            page,

            size
        );
    }

    // ==========================================
    // VERIFY PAYMENT
    // ==========================================

    @PostMapping("/{paymentId}/verify")
    public PaymentResponse verifyPayment(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long paymentId

    ) {

        adminPaymentService.validateAdmin(
            Long.valueOf(jwt.getSubject())
        );

        return verificationService.verifyPayment(
            paymentId
        );
    }

    // ==========================================
    // CREATE REFUND
    // ==========================================

    @PostMapping("/{paymentId}/refunds")
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentRefundResponse createRefund(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long paymentId,

            @RequestHeader("Idempotency-Key")
            String idempotencyKey,

            @Valid @RequestBody
            CreateRefundRequest request

    ) {

        return refundService.createRefund(

            Long.valueOf(jwt.getSubject()),

            paymentId,

            idempotencyKey,

            request
        );
    }
}