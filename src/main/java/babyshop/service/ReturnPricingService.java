package babyshop.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import babyshop.entity.OrderItem;
import babyshop.exception.ApiException;

@Service
public class ReturnPricingService {

    public BigDecimal calculateUnitRefundAmount(
            OrderItem orderItem) {

        validateOrderItem(orderItem);

        return orderItem.getTotalPrice()

                .divide(
                        BigDecimal.valueOf(
                                orderItem.getQuantity()
                        ),
                        2,
                        RoundingMode.DOWN
                );
    }

    public BigDecimal calculateRefundAmount(

            OrderItem orderItem,
            int quantity,
            long previouslyAllocatedQuantity) {

        validateOrderItem(orderItem);

        if (quantity <= 0
                || previouslyAllocatedQuantity < 0
                || previouslyAllocatedQuantity + quantity
                    > orderItem.getQuantity()) {

            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "INVALID_REFUND_QUANTITY",
                    "Gecersiz iade miktari"
            );
        }

        BigDecimal previousAmount = calculateCumulativeAmount(

                orderItem,
                previouslyAllocatedQuantity
        );

        BigDecimal newAmount = calculateCumulativeAmount(

                orderItem,
                previouslyAllocatedQuantity + quantity
        );

        return newAmount.subtract(previousAmount);
    }

    private BigDecimal calculateCumulativeAmount(

            OrderItem orderItem,
            long quantity) {

        return orderItem.getTotalPrice()

                .multiply(BigDecimal.valueOf(quantity))

                .divide(

                        BigDecimal.valueOf(
                                orderItem.getQuantity()
                        ),

                        2,

                        RoundingMode.DOWN
                );
    }

    private void validateOrderItem(OrderItem orderItem) {

        if (orderItem == null
                || orderItem.getQuantity() <= 0
                || orderItem.getTotalPrice() == null
                || orderItem.getTotalPrice().signum() < 0) {

            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "INVALID_ORDER_ITEM_PRICE",
                    "Siparis kalemi fiyat bilgisi gecersiz"
            );
        }
    }
}