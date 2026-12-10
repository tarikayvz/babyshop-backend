package babyshop.service;

import java.util.Map;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import babyshop.enums.ReturnStatus;
import babyshop.exception.ApiException;

@Component
public class ReturnStateMachine {

    private static final Map<ReturnStatus, Set<ReturnStatus>>
            ALLOWED_TRANSITIONS = Map.ofEntries(

            Map.entry(
                    ReturnStatus.REQUESTED,
                    Set.of(
                            ReturnStatus.APPROVED,
                            ReturnStatus.REJECTED,
                            ReturnStatus.CANCELLED
                    )
            ),

            Map.entry(
                    ReturnStatus.APPROVED,
                    Set.of(
                            ReturnStatus.AWAITING_SHIPMENT,
                            ReturnStatus.CANCELLED
                    )
            ),

            Map.entry(
                    ReturnStatus.AWAITING_SHIPMENT,
                    Set.of(
                            ReturnStatus.SHIPPED,
                            ReturnStatus.CANCELLED
                    )
            ),

            Map.entry(
                    ReturnStatus.SHIPPED,
                    Set.of(
                            ReturnStatus.RECEIVED,
                            ReturnStatus.REQUIRES_REVIEW
                    )
            ),

            Map.entry(
                    ReturnStatus.RECEIVED,
                    Set.of(
                            ReturnStatus.INSPECTING,
                            ReturnStatus.REQUIRES_REVIEW
                    )
            ),

            Map.entry(
                    ReturnStatus.INSPECTING,
                    Set.of(
                            ReturnStatus.REFUND_PENDING,
                            ReturnStatus.EXCHANGE_PENDING,
                            ReturnStatus.REJECTED,
                            ReturnStatus.REQUIRES_REVIEW
                    )
            ),

            Map.entry(
                    ReturnStatus.REFUND_PENDING,
                    Set.of(
                            ReturnStatus.REFUNDED,
                            ReturnStatus.REQUIRES_REVIEW
                    )
            ),

            Map.entry(
                    ReturnStatus.REFUNDED,
                    Set.of(ReturnStatus.COMPLETED)
            ),

            Map.entry(
                    ReturnStatus.EXCHANGE_PENDING,
                    Set.of(
                            ReturnStatus.EXCHANGED,
                            ReturnStatus.REQUIRES_REVIEW
                    )
            ),

            Map.entry(
                    ReturnStatus.EXCHANGED,
                    Set.of(ReturnStatus.COMPLETED)
            ),

            Map.entry(
                    ReturnStatus.REQUIRES_REVIEW,
                    Set.of(
                            ReturnStatus.REFUNDED
                    )
            ),

            Map.entry(
                    ReturnStatus.REJECTED,
                    Set.of()
            ),

            Map.entry(
                    ReturnStatus.COMPLETED,
                    Set.of()
            ),

            Map.entry(
                    ReturnStatus.CANCELLED,
                    Set.of()
            )
    );

    public boolean canTransition(

            ReturnStatus currentStatus,
            ReturnStatus targetStatus) {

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

            ReturnStatus currentStatus,
            ReturnStatus targetStatus) {

        if (!canTransition(
                currentStatus,
                targetStatus)) {

            throw new ApiException(

                    HttpStatus.CONFLICT,

                    "INVALID_RETURN_STATUS_TRANSITION",

                    "Gecersiz iade durum gecisi: "
                            + currentStatus
                            + " -> "
                            + targetStatus
            );
        }
    }

    public Set<ReturnStatus> getAllowedTransitions(
            ReturnStatus currentStatus) {

        if (currentStatus == null) {

            return Set.of();
        }

        return ALLOWED_TRANSITIONS.getOrDefault(

                currentStatus,
                Set.of()
        );
    }
}