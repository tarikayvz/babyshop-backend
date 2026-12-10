package babyshop.dto.returns;

import java.time.Instant;

import babyshop.enums.ReturnStatus;
import babyshop.enums.ReturnHistorySource;

public record AdminReturnHistoryResponse(

        Long id,

        Long returnRequestId,

        ReturnStatus previousStatus,

        ReturnStatus newStatus,

        String description,

        ReturnHistorySource source,

        Long changedById,

        Instant createdAt

) {
}