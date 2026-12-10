package babyshop.controller;

import org.springframework.http.HttpStatus;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;

import babyshop.dto.common.PageResponse;

import babyshop.dto.shipping.ShipmentResponse;
import babyshop.dto.shipping.ShipmentSummaryResponse;

import babyshop.exception.ApiException;

import babyshop.service.ShipmentQueryService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/customer/shipments")
@RequiredArgsConstructor
public class CustomerShipmentController {

    private final ShipmentQueryService queryService;

    // ==========================================
    // GET MY SHIPMENTS
    // ==========================================

    @GetMapping
    public PageResponse<ShipmentSummaryResponse>
            getMyShipments(

                @AuthenticationPrincipal Jwt jwt,

                @RequestParam(defaultValue = "0")
                int page,

                @RequestParam(defaultValue = "20")
                int size
    ) {

        return queryService.getCustomerShipments(

            getUserId(jwt),

            page,

            size
        );
    }

    // ==========================================
    // GET SHIPMENT DETAIL
    // ==========================================

    @GetMapping("/{shipmentId}")
    public ShipmentResponse getShipment(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long shipmentId
    ) {

        return queryService.getCustomerShipment(

            getUserId(jwt),

            shipmentId
        );
    }

    // ==========================================
    // GET SHIPMENT BY ORDER
    // ==========================================

    @GetMapping("/order/{orderId}")
    public ShipmentResponse getShipmentByOrder(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long orderId
    ) {

        return queryService.getCustomerShipmentByOrder(

            getUserId(jwt),

            orderId
        );
    }

    // ==========================================
    // AUTHENTICATED USER
    // ==========================================

    private Long getUserId(Jwt jwt) {

        if (jwt == null) {

            throw unauthorized();
        }

        try {

            Long userId =
                    Long.valueOf(jwt.getSubject());

            if (userId <= 0) {

                throw unauthorized();
            }

            return userId;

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