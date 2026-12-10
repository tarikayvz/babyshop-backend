package babyshop.service;

import java.util.Map;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import babyshop.enums.ShipmentStatus;
import babyshop.exception.ApiException;

@Component
public class ShipmentStateMachine {

    private static final Map<
            ShipmentStatus,
            Set<ShipmentStatus>
    > ALLOWED_TRANSITIONS = Map.ofEntries(

        Map.entry(
            ShipmentStatus.PENDING,
            Set.of(
                ShipmentStatus.PREPARING,
                ShipmentStatus.CANCELLED
            )
        ),

        Map.entry(
            ShipmentStatus.PREPARING,
            Set.of(
                ShipmentStatus.READY_TO_SHIP,
                ShipmentStatus.CANCELLED
            )
        ),

        Map.entry(
            ShipmentStatus.READY_TO_SHIP,
            Set.of(
                ShipmentStatus.SHIPPED,
                ShipmentStatus.CANCELLED
            )
        ),

        Map.entry(
            ShipmentStatus.SHIPPED,
            Set.of(
                ShipmentStatus.IN_TRANSIT,
                ShipmentStatus.OUT_FOR_DELIVERY,
                ShipmentStatus.DELIVERED,
                ShipmentStatus.DELIVERY_FAILED,
                ShipmentStatus.RETURNING
            )
        ),

        Map.entry(
            ShipmentStatus.IN_TRANSIT,
            Set.of(
                ShipmentStatus.OUT_FOR_DELIVERY,
                ShipmentStatus.DELIVERED,
                ShipmentStatus.DELIVERY_FAILED,
                ShipmentStatus.RETURNING
            )
        ),

        Map.entry(
            ShipmentStatus.OUT_FOR_DELIVERY,
            Set.of(
                ShipmentStatus.DELIVERED,
                ShipmentStatus.DELIVERY_FAILED,
                ShipmentStatus.RETURNING
            )
        ),

        Map.entry(
            ShipmentStatus.DELIVERY_FAILED,
            Set.of(
                ShipmentStatus.IN_TRANSIT,
                ShipmentStatus.OUT_FOR_DELIVERY,
                ShipmentStatus.RETURNING
            )
        ),

        Map.entry(
            ShipmentStatus.RETURNING,
            Set.of(
                ShipmentStatus.RETURNED
            )
        ),

        Map.entry(
            ShipmentStatus.DELIVERED,
            Set.of()
        ),

        Map.entry(
            ShipmentStatus.RETURNED,
            Set.of()
        ),

        Map.entry(
            ShipmentStatus.CANCELLED,
            Set.of()
        )
    );

    // ==========================================
    // CHECK TRANSITION
    // ==========================================

    public boolean canTransition(

            ShipmentStatus currentStatus,

            ShipmentStatus targetStatus
    ) {

        if (currentStatus == null
                || targetStatus == null) {

            return false;
        }

        if (currentStatus == targetStatus) {

            return true;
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

            ShipmentStatus currentStatus,

            ShipmentStatus targetStatus
    ) {

        if (!canTransition(
                currentStatus,
                targetStatus)) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "INVALID_SHIPMENT_STATUS_TRANSITION",

                "Gecersiz kargo durum gecisi: "

                    + currentStatus

                    + " -> "

                    + targetStatus
            );
        }
    }

    // ==========================================
    // AVAILABLE TRANSITIONS
    // ==========================================

    public Set<ShipmentStatus> getAllowedTransitions(
            ShipmentStatus currentStatus
    ) {

        if (currentStatus == null) {

            return Set.of();
        }

        return ALLOWED_TRANSITIONS.getOrDefault(

            currentStatus,

            Set.of()
        );
    }
}