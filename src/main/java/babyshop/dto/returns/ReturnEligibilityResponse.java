package babyshop.dto.returns;

import java.time.Instant;
import java.util.List;

public record ReturnEligibilityResponse(

        Long orderId,
        String orderNumber,

        boolean eligible,

        String ineligibilityReason,

        Instant deliveredAt,
        Instant returnDeadline,

        List<ReturnEligibleItemResponse> items

) {
}