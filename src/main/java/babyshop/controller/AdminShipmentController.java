package babyshop.controller;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;

import babyshop.dto.common.PageResponse;

import babyshop.dto.shipping.ShipmentResponse;
import babyshop.dto.shipping.ShipmentSummaryResponse;
import babyshop.dto.shipping.ShipmentTrackingRequest;
import babyshop.dto.shipping.ShipmentStatusUpdateRequest;

import babyshop.enums.ShipmentStatus;

import babyshop.exception.ApiException;

import babyshop.service.ShipmentQueryService;
import babyshop.service.ShipmentTrackingService;
import babyshop.service.ShipmentStatusService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/shipments")
@RequiredArgsConstructor
public class AdminShipmentController {

    private final ShipmentQueryService queryService;

    private final ShipmentTrackingService trackingService;

    private final ShipmentStatusService statusService;

    // ==========================================
    // GET ALL SHIPMENTS
    // ==========================================

    @GetMapping
    public PageResponse<ShipmentSummaryResponse>
            getAll(

                @RequestParam(required = false)
                ShipmentStatus status,

                @RequestParam(defaultValue = "0")
                int page,

                @RequestParam(defaultValue = "20")
                int size
    ) {

        return queryService.getAdminShipments(

            status,

            page,

            size
        );
    }

    // ==========================================
    // GET SHIPMENT DETAIL
    // ==========================================

    @GetMapping("/{shipmentId}")
    public ShipmentResponse getById(

            @PathVariable Long shipmentId
    ) {

        return queryService.getAdminShipment(
                shipmentId
        );
    }

    // ==========================================
    // GET SHIPMENT BY ORDER
    // ==========================================

    @GetMapping("/order/{orderId}")
    public ShipmentResponse getByOrder(

            @PathVariable Long orderId
    ) {

        return queryService.getAdminShipmentByOrder(
                orderId
        );
    }

    // ==========================================
    // UPDATE TRACKING
    // ==========================================

    @PatchMapping("/{shipmentId}/tracking")
    public ShipmentResponse updateTracking(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long shipmentId,

            @Valid
            @RequestBody
            ShipmentTrackingRequest request
    ) {

        return trackingService.updateTracking(

            getAdminId(jwt),

            shipmentId,

            request
        );
    }

    // ==========================================
    // UPDATE STATUS
    // ==========================================

    @PatchMapping("/{shipmentId}/status")
    public ShipmentResponse updateStatus(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long shipmentId,

            @Valid
            @RequestBody
            ShipmentStatusUpdateRequest request
    ) {

        return statusService.updateStatus(

            getAdminId(jwt),

            shipmentId,

            request
        );
    }

    // ==========================================
    // AUTHENTICATED ADMIN
    // ==========================================

    private Long getAdminId(Jwt jwt) {

        if (jwt == null) {

            throw unauthorized();
        }

        try {

            Long adminId =
                    Long.valueOf(jwt.getSubject());

            if (adminId <= 0) {

                throw unauthorized();
            }

            return adminId;

        } catch (NumberFormatException exception) {

            throw unauthorized();
        }
    }

    private ApiException unauthorized() {

        return new ApiException(

            HttpStatus.UNAUTHORIZED,

            "INVALID_AUTHENTICATED_USER",

            "Gecerli kullanici kimligi bulunamadi"
        );
    }
}