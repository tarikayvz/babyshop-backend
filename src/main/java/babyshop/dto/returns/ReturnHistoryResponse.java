package babyshop.dto.returns;

import java.time.Instant;

import babyshop.enums.ReturnHistorySource;
import babyshop.enums.ReturnStatus;

public record ReturnHistoryResponse(

        Long id,
        Long returnRequestId,

        ReturnStatus previousStatus,
        ReturnStatus newStatus,

        String description,

        ReturnHistorySource source,

        Instant createdAt

) {
}