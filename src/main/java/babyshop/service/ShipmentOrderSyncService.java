package babyshop.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.entity.Order;
import babyshop.entity.Shipment;
import babyshop.entity.User;

import babyshop.enums.OrderStatus;
import babyshop.enums.ShipmentStatus;
import babyshop.enums.ShipmentHistorySource;

import babyshop.exception.ApiException;

import babyshop.repository.ShipmentRepository;
import babyshop.repository.OrderRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ShipmentOrderSyncService {

    private static final ZoneId ZONE_ID =
            ZoneId.of("Europe/Istanbul");

    private final ShipmentRepository shipmentRepository;

    private final OrderRepository orderRepository;

    private final ShipmentStateMachine shipmentStateMachine;

    private final OrderStateMachine orderStateMachine;

    private final ShipmentHistoryService shipmentHistoryService;

    private final OrderStatusHistoryService orderHistoryService;
    private final CommerceMailService commerceMailService;

    // ==========================================
    // SYNC FROM ORDER
    // ==========================================

    @Transactional(propagation = Propagation.MANDATORY)
    public void syncFromOrder(

            Order order,

            String reason,

            User changedBy
    ) {

        ShipmentStatus targetStatus = switch (
                order.getStatus()) {

            case PREPARING ->
                ShipmentStatus.PREPARING;

            case READY_TO_SHIP ->
                ShipmentStatus.READY_TO_SHIP;

            case SHIPPED ->
                ShipmentStatus.SHIPPED;

            case DELIVERED ->
                ShipmentStatus.DELIVERED;

            case CANCELLED, EXPIRED ->
                ShipmentStatus.CANCELLED;

            default -> null;
        };

        if (targetStatus == null) {

            return;
        }

        Shipment shipment = shipmentRepository

                .findByOrderIdForUpdate(order.getId())

                .orElse(null);

        // Legacy orders may not have a shipment.

        if (shipment == null) {

            if (targetStatus == ShipmentStatus.CANCELLED) {

                return;
            }

            throw new ApiException(

                HttpStatus.CONFLICT,

                "ORDER_SHIPMENT_NOT_FOUND",

                "Siparise ait kargo kaydi bulunamadi"
            );
        }

        ShipmentHistorySource source =

                changedBy != null
                    && changedBy.getRole()
                        == babyshop.enums.UserRole.ADMIN

                ? ShipmentHistorySource.ADMIN

                : ShipmentHistorySource.SYSTEM;

        applyShipmentStatus(

            shipment,

            targetStatus,

            reason,

            null,

            source,

            changedBy
        );
    }

    // ==========================================
    // SYNC FROM SHIPMENT
    // ==========================================

    @Transactional(propagation = Propagation.MANDATORY)
    public void syncFromShipment(

            Order order,

            Shipment shipment,

            ShipmentStatus targetStatus,

            String description,

            String location,

            User admin
    ) {

        OrderStatus targetOrderStatus =
                switch (targetStatus) {

            case PREPARING ->
                OrderStatus.PREPARING;

            case READY_TO_SHIP ->
                OrderStatus.READY_TO_SHIP;

            case SHIPPED ->
                OrderStatus.SHIPPED;

            case DELIVERED ->
                OrderStatus.DELIVERED;

            default -> null;
        };

        if (targetOrderStatus != null

                && order.getStatus()
                    != targetOrderStatus) {

            orderStateMachine.validateTransition(

                order.getStatus(),

                targetOrderStatus
            );
        }

        applyShipmentStatus(

            shipment,

            targetStatus,

            description,

            location,

            ShipmentHistorySource.ADMIN,

            admin
        );

        if (targetOrderStatus == null

                || order.getStatus()
                    == targetOrderStatus) {

            return;
        }

        OrderStatus previousStatus =
                order.getStatus();

        order.setStatus(targetOrderStatus);

        orderRepository.save(order);

        orderHistoryService.record(

            order,

            previousStatus,

            targetOrderStatus,

            description,

            admin
        );
    }

    // ==========================================
    // APPLY SHIPMENT STATUS
    // ==========================================

    private void applyShipmentStatus(

            Shipment shipment,

            ShipmentStatus targetStatus,

            String description,

            String location,

            ShipmentHistorySource source,

            User changedBy
    ) {

        ShipmentStatus previousStatus =
                shipment.getStatus();

        if (previousStatus == targetStatus) {

            return;
        }

        shipmentStateMachine.validateTransition(

            previousStatus,

            targetStatus
        );

        Instant now = Instant.now();

        switch (targetStatus) {

            case SHIPPED -> {

                if (!shipment.hasTrackingNumber()) {

                    throw new ApiException(

                        HttpStatus.CONFLICT,

                        "TRACKING_NUMBER_REQUIRED",

                        "Kargo takip numarasi zorunludur"
                    );
                }

                shipment.setShippedAt(now);

                shipment.setEstimatedDeliveryDate(

                    LocalDate.now(ZONE_ID)

                        .plusDays(
                            shipment.getMaxDeliveryDays()
                        )
                );
            }

            case DELIVERED -> {

                shipment.setDeliveredAt(now);
            }

            case RETURNED -> {

                shipment.setReturnedAt(now);
            }

            case CANCELLED -> {

                shipment.setCancelledAt(now);

                shipment.setCancellationReason(
                        description
                );
            }

            default -> {
                // No additional fields required.
            }
        }

        shipment.setStatus(targetStatus);

        shipmentRepository.saveAndFlush(shipment);

        commerceMailService.shipmentStatusChanged(shipment);

        shipmentHistoryService.record(

            shipment,

            previousStatus,

            targetStatus,

            description,

            location,

            source,

            changedBy
        );
    }
}
