package babyshop.service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import babyshop.entity.Order;
import babyshop.entity.Shipment;

import babyshop.enums.OrderStatus;
import babyshop.enums.OrderStockStatus;
import babyshop.enums.PaymentStatus;

import babyshop.exception.ApiException;
import babyshop.repository.ShipmentRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReturnPolicyService {

    private final ShipmentRepository shipmentRepository;

    @Value("${app.returns.return-window-days:14}")
    private int returnWindowDays;

    // ==========================================
    // ELIGIBILITY CHECK
    // ==========================================

    public EligibilityResult evaluate(Order order) {

        validateConfiguration();

        Shipment shipment = shipmentRepository
                .findByOrderId(order.getId())
                .orElse(null);

        Instant deliveredAt = shipment != null
                ? shipment.getDeliveredAt()
                : null;

        Instant deadline = deliveredAt != null
                ? deliveredAt.plus(
                        returnWindowDays,
                        ChronoUnit.DAYS
                )
                : null;

        if (order.getStatus() != OrderStatus.DELIVERED) {

            return rejected(

                    "ORDER_NOT_DELIVERED",
                    "Siparis henuz teslim edilmedi",
                    deliveredAt,
                    deadline
            );
        }

        if (order.getPaymentStatus() != PaymentStatus.PAID
                && order.getPaymentStatus()
                    != PaymentStatus.PARTIALLY_REFUNDED) {

            return rejected(

                    "ORDER_NOT_REFUNDABLE",
                    "Siparis odeme durumu iadeye uygun degil",
                    deliveredAt,
                    deadline
            );
        }

        if (order.getStockStatus()
                != OrderStockStatus.COMMITTED) {

            return rejected(

                    "INVALID_ORDER_STOCK_STATUS",
                    "Siparis stok durumu iadeye uygun degil",
                    deliveredAt,
                    deadline
            );
        }

        if (shipment == null
                || !shipment.isDelivered()
                || deliveredAt == null) {

            return rejected(

                    "DELIVERY_NOT_VERIFIED",
                    "Siparis teslimati dogrulanamadi",
                    deliveredAt,
                    deadline
            );
        }

        if (Instant.now().isAfter(deadline)) {

            return rejected(

                    "RETURN_WINDOW_EXPIRED",
                    "Standart iade suresi dolmus",
                    deliveredAt,
                    deadline
            );
        }

        return new EligibilityResult(

                true,
                null,
                null,
                deliveredAt,
                deadline
        );
    }

    // ==========================================
    // STRICT VALIDATION
    // ==========================================

    public void validate(Order order) {

        EligibilityResult result = evaluate(order);

        if (!result.eligible()) {

            throw new ApiException(

                    HttpStatus.CONFLICT,
                    result.errorCode(),
                    result.reason()
            );
        }
    }

    private void validateConfiguration() {

        if (returnWindowDays < 1
                || returnWindowDays > 365) {

            throw new IllegalStateException(
                    "Invalid return window configuration"
            );
        }
    }

    private EligibilityResult rejected(

            String errorCode,
            String reason,
            Instant deliveredAt,
            Instant deadline) {

        return new EligibilityResult(

                false,
                errorCode,
                reason,
                deliveredAt,
                deadline
        );
    }

    public record EligibilityResult(

            boolean eligible,
            String errorCode,
            String reason,
            Instant deliveredAt,
            Instant returnDeadline

    ) {
    }
}