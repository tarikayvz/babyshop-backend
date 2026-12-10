package babyshop.controller;

import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;

import babyshop.dto.payment.InitializePaymentRequest;
import babyshop.dto.payment.InitializePaymentResponse;
import babyshop.dto.payment.PaymentResponse;
import babyshop.dto.payment.CustomerRefundResponse;

import babyshop.service.PaymentService;
import babyshop.service.CustomerPaymentService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/customer/payments")
@RequiredArgsConstructor
public class CustomerPaymentController {

    private final PaymentService paymentService;

    private final CustomerPaymentService
            customerPaymentService;

    // ==========================================
    // INITIALIZE PAYMENT
    // ==========================================

    @PostMapping("/initialize")
    @ResponseStatus(HttpStatus.CREATED)
    public InitializePaymentResponse initializePayment(

            @AuthenticationPrincipal Jwt jwt,

            @RequestHeader("Idempotency-Key")
            String idempotencyKey,

            @Valid @RequestBody
            InitializePaymentRequest request

    ) {

        return paymentService.initializePayment(

            Long.valueOf(jwt.getSubject()),

            idempotencyKey,

            request
        );
    }

    // ==========================================
    // GET PAYMENT
    // ==========================================

    @GetMapping("/{paymentId}")
    public PaymentResponse getPayment(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long paymentId

    ) {

        return customerPaymentService.getPayment(

            Long.valueOf(jwt.getSubject()),

            paymentId
        );
    }

    // ==========================================
    // GET ORDER PAYMENTS
    // ==========================================

    @GetMapping("/order/{orderId}")
    public List<PaymentResponse> getOrderPayments(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long orderId

    ) {

        return customerPaymentService.getOrderPayments(

            Long.valueOf(jwt.getSubject()),

            orderId
        );
    }

    // ==========================================
    // GET REFUNDS
    // ==========================================

    @GetMapping("/{paymentId}/refunds")
    public List<CustomerRefundResponse> getRefunds(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long paymentId

    ) {

        return customerPaymentService.getRefunds(

            Long.valueOf(jwt.getSubject()),

            paymentId
        );
    }
}