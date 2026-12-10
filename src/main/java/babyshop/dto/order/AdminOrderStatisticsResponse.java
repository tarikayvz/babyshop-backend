package babyshop.dto.order;

import java.math.BigDecimal;

public record AdminOrderStatisticsResponse(

    long totalOrders,

    long pendingPaymentOrders,

    long confirmedOrders,

    long preparingOrders,

    long readyToShipOrders,

    long shippedOrders,

    long deliveredOrders,

    long cancelledOrders,

    long expiredOrders,

    long paidOrders,

    long todayOrders,

    BigDecimal totalPaidAmount,

    BigDecimal todayPaidAmount,

    String currency

) {
}