package babyshop.controller;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import org.springframework.context.annotation.Profile;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;

import babyshop.dto.payment.PaymentResponse;

import babyshop.service.AdminPaymentService;
import babyshop.service.MockPaymentSimulationService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/mock-payments")
@RequiredArgsConstructor
@Profile("dev & !prod & !production")
@ConditionalOnProperty(

    prefix = "app.payment.mock",

    name = "enabled",

    havingValue = "true"
)
public class MockPaymentController {

    private final MockPaymentSimulationService
            simulationService;

    private final AdminPaymentService
            adminPaymentService;

    // ==========================================
    // SIMULATE SUCCESS
    // ==========================================

    @PostMapping("/{paymentId}/success")
    public PaymentResponse simulateSuccess(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long paymentId

    ) {

        adminPaymentService.validateAdmin(
            Long.valueOf(jwt.getSubject())
        );

        return simulationService.simulatePayment(

            paymentId,

            true
        );
    }

    // ==========================================
    // SIMULATE FAILURE
    // ==========================================

    @PostMapping("/{paymentId}/failure")
    public PaymentResponse simulateFailure(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long paymentId

    ) {

        adminPaymentService.validateAdmin(
            Long.valueOf(jwt.getSubject())
        );

        return simulationService.simulatePayment(

            paymentId,

            false
        );
    }
}