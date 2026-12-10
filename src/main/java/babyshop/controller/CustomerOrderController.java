package babyshop.controller;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import babyshop.dto.common.PageResponse;

import babyshop.dto.order.CreateOrderRequest;
import babyshop.dto.order.CancelOrderRequest;
import babyshop.dto.order.OrderResponse;
import babyshop.dto.order.OrderSummaryResponse;

import babyshop.enums.OrderStatus;

import babyshop.exception.ApiException;

import babyshop.service.CheckoutService;
import babyshop.service.CustomerOrderService;
import babyshop.service.OrderStatusService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/customer/orders")
@RequiredArgsConstructor
public class CustomerOrderController {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final CheckoutService checkoutService;

    private final CustomerOrderService customerOrderService;

    private final OrderStatusService orderStatusService;

    // ==========================================
    // CREATE ORDER
    // ==========================================

    @PostMapping
    public ResponseEntity<OrderResponse> createOrder(

            @AuthenticationPrincipal Jwt jwt,

            @RequestHeader("Idempotency-Key")
            String idempotencyKey,

            @Valid @RequestBody
            CreateOrderRequest request) {

        OrderResponse response =
                checkoutService.createOrder(

                    getUserId(jwt),

                    idempotencyKey,

                    request
                );

        return ResponseEntity

                .status(HttpStatus.CREATED)

                .body(response);
    }

    // ==========================================
    // GET MY ORDERS
    // ==========================================

    @GetMapping
    public ResponseEntity<PageResponse<OrderSummaryResponse>>
            getMyOrders(

                @AuthenticationPrincipal Jwt jwt,

                @RequestParam(required = false)
                OrderStatus status,

                @RequestParam(defaultValue = "0")
                int page,

                @RequestParam(defaultValue = "20")
                int size) {

        PageResponse<OrderSummaryResponse> response =
                PageResponse.from(

                    customerOrderService.getOrders(

                        getUserId(jwt),

                        status,

                        page,

                        size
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

        OrderResponse response =
                customerOrderService.getOrder(

                    getUserId(jwt),

                    orderId
                );

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // GET ORDER BY NUMBER
    // ==========================================

    @GetMapping("/number/{orderNumber}")
    public ResponseEntity<OrderResponse> getOrderByNumber(

            @AuthenticationPrincipal Jwt jwt,

            @PathVariable String orderNumber) {

        OrderResponse response =
                customerOrderService.getOrderByNumber(

                    getUserId(jwt),

                    orderNumber
                );

        return ResponseEntity.ok(response);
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

        OrderResponse response =
                orderStatusService.cancelCustomerOrder(

                    getUserId(jwt),

                    orderId,

                    request.reason()
                );

        return ResponseEntity.ok(response);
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
    // GET AUTHENTICATED USER ID
    // ==========================================

    private Long getUserId(Jwt jwt) {

        if (jwt == null || jwt.getSubject() == null) {

            throw invalidAuthenticatedUser();
        }

        try {

            Long userId = Long.valueOf(
                jwt.getSubject()
            );

            if (userId <= 0) {

                throw invalidAuthenticatedUser();
            }

            return userId;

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