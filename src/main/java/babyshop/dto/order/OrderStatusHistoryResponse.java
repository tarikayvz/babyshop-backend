package babyshop.dto.order;

import java.time.Instant;

import babyshop.enums.OrderStatus;

public record OrderStatusHistoryResponse(

    Long id,

    OrderStatus previousStatus,

    OrderStatus newStatus,

    String reason,

    Instant createdAt

) {
}