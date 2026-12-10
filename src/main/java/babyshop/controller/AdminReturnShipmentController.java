package babyshop.controller;

import org.springframework.http.HttpStatus;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;

import babyshop.dto.returns.AdminReturnResponse;
import babyshop.dto.returns.CreateReturnShipmentRequest;
import babyshop.dto.returns.ReturnShipmentTrackingRequest;
import babyshop.dto.returns.ReturnShipmentStatusRequest;

import babyshop.exception.ApiException;

import babyshop.service.ReturnShipmentService;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/returns/{returnId}/shipment")
@RequiredArgsConstructor
public class AdminReturnShipmentController {

    private final ReturnShipmentService shipmentService;

    // ==========================================
    // CREATE SHIPMENT
    // ==========================================

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AdminReturnResponse createShipment(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long returnId,

            @Valid @RequestBody
            CreateReturnShipmentRequest request) {

        return shipmentService.createShipment(

                getAdminId(jwt),

                returnId,

                request
        );
    }

    // ==========================================
    // UPDATE TRACKING
    // ==========================================

    @PatchMapping("/tracking")
    public AdminReturnResponse updateTracking(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long returnId,

            @Valid @RequestBody
            ReturnShipmentTrackingRequest request) {

        return shipmentService.updateAdminTracking(

                getAdminId(jwt),

                returnId,

                request
        );
    }

    // ==========================================
    // UPDATE STATUS
    // ==========================================

    @PatchMapping("/status")
    public AdminReturnResponse updateStatus(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long returnId,

            @Valid @RequestBody
            ReturnShipmentStatusRequest request) {

        return shipmentService.updateShipmentStatus(

                getAdminId(jwt),

                returnId,

                request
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