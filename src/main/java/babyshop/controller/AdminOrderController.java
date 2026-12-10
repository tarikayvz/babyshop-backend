package babyshop.controller;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import babyshop.dto.common.PageResponse;

import babyshop.dto.order.AdminOrderFilterRequest;
import babyshop.dto.order.AdminOrderSummaryResponse;
import babyshop.dto.order.AdminOrderStatisticsResponse;
import babyshop.dto.order.OrderResponse;
import babyshop.dto.order.CancelOrderRequest;
import babyshop.dto.order.UpdateOrderStatusRequest;

import babyshop.exception.ApiException;

import babyshop.service.AdminOrderService;
import babyshop.service.OrderStatusService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin/orders")
@RequiredArgsConstructor
public class AdminOrderController {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final AdminOrderService adminOrderService;

    private final OrderStatusService orderStatusService;

    // ==========================================
    // GET ALL ORDERS
    // ==========================================

    @GetMapping
    public ResponseEntity<PageResponse<AdminOrderSummaryResponse>>
            getOrders(

                @AuthenticationPrincipal Jwt jwt,

                @Valid @ModelAttribute
                AdminOrderFilterRequest request) {

        PageResponse<AdminOrderSummaryResponse> response =
                PageResponse.from(

                    adminOrderService.getOrders(

                        getAdminId(jwt),

                        request
                    )
                );

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // GET ORDER DETAIL
    // ==========================================

    @GetMapping("/{orderId}")
    public ResponseEntity<OrderResponse> getOrder(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long orderId) {

        validateOrderId(orderId);

        return ResponseEntity.ok(

            adminOrderService.getOrder(

                getAdminId(jwt),

                orderId
            )
        );
    }

    // ==========================================
    // GET ORDER BY NUMBER
    // ==========================================

    @GetMapping("/number/{orderNumber}")
    public ResponseEntity<OrderResponse> getOrderByNumber(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable String orderNumber) {

        return ResponseEntity.ok(

            adminOrderService.getOrderByNumber(

                getAdminId(jwt),

                orderNumber
            )
        );
    }

    // ==========================================
    // UPDATE ORDER STATUS
    // ==========================================

    @PatchMapping("/{orderId}/status")
    public ResponseEntity<OrderResponse> updateStatus(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long orderId,

            @Valid @RequestBody
            UpdateOrderStatusRequest request) {

        validateOrderId(orderId);

        return ResponseEntity.ok(

            orderStatusService.updateAdminStatus(

                getAdminId(jwt),

                orderId,

                request.status(),

                request.reason()
            )
        );
    }

    // ==========================================
    // CANCEL ORDER
    // ==========================================

    @PatchMapping("/{orderId}/cancel")
    public ResponseEntity<OrderResponse> cancelOrder(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable Long orderId,

            @Valid @RequestBody
            CancelOrderRequest request) {

        validateOrderId(orderId);

        return ResponseEntity.ok(

            orderStatusService.cancelAdminOrder(

                getAdminId(jwt),

                orderId,

                request.reason()
            )
        );
    }

    // ==========================================
    // ORDER STATISTICS
    // ==========================================

    @GetMapping("/statistics")
    public ResponseEntity<AdminOrderStatisticsResponse>
            getStatistics(

                @AuthenticationPrincipal Jwt jwt) {

        return ResponseEntity.ok(

            adminOrderService.getStatistics(
                getAdminId(jwt)
            )
        );
    }

    // ==========================================
    // VALIDATE ORDER ID
    // ==========================================

    private void validateOrderId(Long orderId) {

        if (orderId == null || orderId <= 0) {

            throw new ApiException(

                HttpStatus.BAD_REQUEST,

                "INVALID_ORDER_ID",

                "Gecersiz siparis ID"
            );
        }
    }

    // ==========================================
    // GET ADMIN ID
    // ==========================================

    private Long getAdminId(Jwt jwt) {

        if (jwt == null || jwt.getSubject() == null) {

            throw invalidAuthenticatedUser();
        }

        try {

            Long adminId =
                    Long.valueOf(jwt.getSubject());

            if (adminId <= 0) {

                throw invalidAuthenticatedUser();
            }

            return adminId;

        } catch (NumberFormatException exception) {

            throw invalidAuthenticatedUser();
        }
    }

    private ApiException invalidAuthenticatedUser() {

        return new ApiException(

            HttpStatus.UNAUTHORIZED,

            "INVALID_AUTHENTICATED_USER",

            "Gecersiz kullanici kimligi"
        );
    }
}