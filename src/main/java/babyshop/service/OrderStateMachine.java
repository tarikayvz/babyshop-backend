package babyshop.service;

import java.util.Map;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import babyshop.enums.OrderStatus;
import babyshop.exception.ApiException;

@Component
public class OrderStateMachine {

    private static final Map<OrderStatus, Set<OrderStatus>>
            ALLOWED_TRANSITIONS = Map.of(

        OrderStatus.PENDING_PAYMENT, Set.of(
            OrderStatus.CONFIRMED,
            OrderStatus.CANCELLED,
            OrderStatus.EXPIRED
        ),

        OrderStatus.CONFIRMED, Set.of(
            OrderStatus.PREPARING,
            OrderStatus.CANCELLED
        ),

        OrderStatus.PREPARING, Set.of(
            OrderStatus.READY_TO_SHIP
        ),

        OrderStatus.READY_TO_SHIP, Set.of(
            OrderStatus.SHIPPED
        ),

        OrderStatus.SHIPPED, Set.of(
            OrderStatus.DELIVERED
        ),

        OrderStatus.DELIVERED, Set.of(),

        OrderStatus.CANCELLED, Set.of(),

        OrderStatus.EXPIRED, Set.of()
    );

    // ==========================================
    // CHECK TRANSITION
    // ==========================================

    public boolean canTransition(

            OrderStatus currentStatus,

            OrderStatus targetStatus) {

        if (currentStatus == null
                || targetStatus == null) {

            return false;
        }

        return ALLOWED_TRANSITIONS

                .getOrDefault(
                    currentStatus,
                    Set.of()
                )

                .contains(targetStatus);
    }

    // ==========================================
    // VALIDATE TRANSITION
    // ==========================================

    public void validateTransition(

            OrderStatus currentStatus,

            OrderStatus targetStatus) {

        if (!canTransition(
                currentStatus,
                targetStatus)) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "INVALID_ORDER_STATUS_TRANSITION",

                "Gecersiz siparis durum gecisi: "
                    + currentStatus
                    + " -> "
                    + targetStatus
            );
        }
    }

    // ==========================================
    // TERMINAL STATUS
    // ==========================================

    public boolean isTerminal(OrderStatus status) {

        return status == OrderStatus.DELIVERED

                || status == OrderStatus.CANCELLED

                || status == OrderStatus.EXPIRED;
    }
}