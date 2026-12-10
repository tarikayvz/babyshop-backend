package babyshop.dto.returns;

import java.math.BigDecimal;

public record ReturnRefundContext(

        Long returnId,

        Long paymentId,

        String idempotencyKey,

        BigDecimal amount,

        String reason,

        boolean alreadyCompleted

) {
}