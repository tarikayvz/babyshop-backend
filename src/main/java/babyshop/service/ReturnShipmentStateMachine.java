package babyshop.service;

import java.util.Map;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import babyshop.enums.ReturnShipmentStatus;
import babyshop.exception.ApiException;

@Component
public class ReturnShipmentStateMachine {

    private static final Map<
            ReturnShipmentStatus,
            Set<ReturnShipmentStatus>
            > ALLOWED_TRANSITIONS = Map.of(

            ReturnShipmentStatus.PENDING,
            Set.of(
                    ReturnShipmentStatus.SHIPPED,
                    ReturnShipmentStatus.CANCELLED
            ),

            ReturnShipmentStatus.SHIPPED,
            Set.of(
                    ReturnShipmentStatus.IN_TRANSIT,
                    ReturnShipmentStatus.DELIVERED,
                    ReturnShipmentStatus.DELIVERY_FAILED
            ),

            ReturnShipmentStatus.IN_TRANSIT,
            Set.of(
                    ReturnShipmentStatus.DELIVERED,
                    ReturnShipmentStatus.DELIVERY_FAILED
            ),

            ReturnShipmentStatus.DELIVERY_FAILED,
            Set.of(
                    ReturnShipmentStatus.IN_TRANSIT,
                    ReturnShipmentStatus.DELIVERED
            ),

            ReturnShipmentStatus.DELIVERED,
            Set.of(),

            ReturnShipmentStatus.CANCELLED,
            Set.of()
    );

    public boolean canTransition(

            ReturnShipmentStatus currentStatus,
            ReturnShipmentStatus targetStatus) {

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

    public void validateTransition(

            ReturnShipmentStatus currentStatus,
            ReturnShipmentStatus targetStatus) {

        if (!canTransition(
                currentStatus,
                targetStatus)) {

            throw new ApiException(

                    HttpStatus.CONFLICT,

                    "INVALID_RETURN_SHIPMENT_TRANSITION",

                    "Gecersiz iade kargo durum gecisi: "
                            + currentStatus
                            + " -> "
                            + targetStatus
            );
        }
    }

    public Set<ReturnShipmentStatus> getAllowedTransitions(
            ReturnShipmentStatus currentStatus) {

        if (currentStatus == null) {

            return Set.of();
        }

        return ALLOWED_TRANSITIONS.getOrDefault(

                currentStatus,
                Set.of()
        );
    }
}