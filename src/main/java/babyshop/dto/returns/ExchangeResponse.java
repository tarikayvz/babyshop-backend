package babyshop.dto.returns;

import java.time.Instant;
import java.util.List;

import babyshop.enums.ExchangeStatus;

public record ExchangeResponse(

        Long id,

        Long returnId,

        String exchangeNumber,

        ExchangeStatus status,

        String carrierName,

        String trackingNumber,

        List<ExchangeItemResponse> items,

        Instant shippedAt,

        Instant deliveredAt,

        Instant createdAt

) {
}