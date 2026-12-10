package babyshop.controller;

import org.springframework.http.HttpStatus;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;

import babyshop.dto.returns.AdminReturnResponse;

import babyshop.exception.ApiException;

import babyshop.service.ReturnRefundService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/returns/{returnId}/refund")
@RequiredArgsConstructor
public class AdminReturnRefundController {

    private final ReturnRefundService refundService;

    // ==========================================
    // PROCESS REFUND
    // ==========================================

    @PostMapping
    public AdminReturnResponse processRefund(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long returnId) {

        return refundService.processRefund(

                getAdminId(jwt),

                returnId
        );
    }

    // ==========================================
    // SYNCHRONIZE REFUND
    // ==========================================

    @PostMapping("/synchronize")
    public AdminReturnResponse synchronizeRefund(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long returnId) {

        return refundService.synchronizeRefund(

                getAdminId(jwt),

                returnId
        );
    }

    // ==========================================
    // AUTHENTICATION
    // ==========================================

    private Long getAdminId(Jwt jwt) {

        try {

            if (jwt == null) {

                throw new IllegalArgumentException();
            }

            Long adminId =
                    Long.valueOf(jwt.getSubject());

            if (adminId <= 0) {

                throw new IllegalArgumentException();
            }

            return adminId;

        } catch (IllegalArgumentException exception) {

            throw new ApiException(

                    HttpStatus.UNAUTHORIZED,

                    "INVALID_AUTHENTICATED_USER",

                    "Gecersiz kullanici kimligi"
            );
        }
    }
}