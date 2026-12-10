package babyshop.controller;

import org.springframework.http.HttpStatus;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;

import babyshop.dto.returns.ReturnResponse;
import babyshop.dto.returns.ReturnShipmentTrackingRequest;

import babyshop.exception.ApiException;

import babyshop.service.ReturnShipmentService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/customer/returns/{returnId}/shipment")
@RequiredArgsConstructor
public class CustomerReturnShipmentController {

    private final ReturnShipmentService shipmentService;

    // ==========================================
    // SUBMIT TRACKING
    // ==========================================

    @PatchMapping("/tracking")
    public ReturnResponse submitTracking(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long returnId,

            @Valid @RequestBody
            ReturnShipmentTrackingRequest request) {

        return shipmentService.submitCustomerTracking(

                getUserId(jwt),

                returnId,

                request
        );
    }

    // ==========================================
    // AUTHENTICATION
    // ==========================================

    private Long getUserId(Jwt jwt) {

        try {

            if (jwt == null) {

                throw new IllegalArgumentException();
            }

            Long userId =
                    Long.valueOf(jwt.getSubject());

            if (userId <= 0) {

                throw new IllegalArgumentException();
            }

            return userId;

        } catch (IllegalArgumentException exception) {

            throw new ApiException(

                    HttpStatus.UNAUTHORIZED,

                    "INVALID_AUTHENTICATED_USER",

                    "Gecersiz kullanici kimligi"
            );
        }
    }
}