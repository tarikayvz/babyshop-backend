package babyshop.scheduler;

import java.time.Instant;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;

import org.springframework.data.domain.PageRequest;

import org.springframework.scheduling.annotation.Scheduled;

import org.springframework.stereotype.Component;

import babyshop.enums.OrderStatus;

import babyshop.repository.OrderRepository;

import babyshop.service.OrderStatusService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderExpirationScheduler {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final OrderRepository orderRepository;

    private final OrderStatusService orderStatusService;

    // ==========================================
    // CONFIGURATION
    // ==========================================

    @Value("${app.checkout.expiration-enabled:true}")
    private boolean enabled;

    @Value("${app.checkout.expiration-batch-size:100}")
    private int batchSize;

    // ==========================================
    // EXPIRE UNPAID ORDERS
    // ==========================================

    @Scheduled(

        fixedDelayString =
            "${app.checkout.expiration-check-ms:60000}",

        initialDelayString =
            "${app.checkout.expiration-initial-delay-ms:30000}"
    )
    public void expireUnpaidOrders() {

        if (!enabled) {

            return;
        }

        int effectiveBatchSize =
                Math.max(
                    1,
                    Math.min(batchSize, 500)
                );

        List<Long> expiredOrderIds;

        try {

            expiredOrderIds =
                    orderRepository.findExpiredOrderIds(

                        OrderStatus.PENDING_PAYMENT,

                        Instant.now(),

                        PageRequest.of(
                            0,
                            effectiveBatchSize
                        )
                    );

        } catch (Exception exception) {

            log.error(

                "Expired order query failed",

                exception
            );

            return;
        }

        if (expiredOrderIds.isEmpty()) {

            return;
        }

        int expiredCount = 0;

        int failedCount = 0;

        for (Long orderId : expiredOrderIds) {

            try {

                boolean expired =
                        orderStatusService.expireOrder(
                            orderId
                        );

                if (expired) {

                    expiredCount++;

                    log.info(

                        "Order expired successfully. orderId={}",

                        orderId
                    );
                }

            } catch (Exception exception) {

                failedCount++;

                log.error(

                    "Order expiration failed. orderId={}",

                    orderId,

                    exception
                );
            }
        }

        log.info(

            "Order expiration completed. "
                + "found={}, expired={}, failed={}",

            expiredOrderIds.size(),

            expiredCount,

            failedCount
        );
    }
}