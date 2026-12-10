package babyshop.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.shipping.ShipmentResponse;
import babyshop.dto.shipping.ShipmentStatusUpdateRequest;

import babyshop.entity.Order;
import babyshop.entity.Shipment;
import babyshop.entity.User;

import babyshop.enums.OrderStatus;
import babyshop.enums.OrderStockStatus;
import babyshop.enums.PaymentStatus;
import babyshop.enums.ShipmentStatus;
import babyshop.enums.UserRole;

import babyshop.exception.ApiException;

import babyshop.repository.OrderRepository;
import babyshop.repository.ShipmentRepository;
import babyshop.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ShipmentStatusService {

    private final ShipmentRepository shipmentRepository;

    private final OrderRepository orderRepository;

    private final UserRepository userRepository;

    private final ShipmentOrderSyncService syncService;

    private final ShipmentQueryService queryService;

    private final EntityManager entityManager;

    // ==========================================
    // UPDATE SHIPMENT STATUS
    // ==========================================

    @Transactional
    public ShipmentResponse updateStatus(

            Long adminId,

            Long shipmentId,

            ShipmentStatusUpdateRequest request
    ) {

        User admin = findActiveAdmin(adminId);

        // ======================================
        // FIND ORDER ID
        // ======================================

        Shipment existingShipment =
                shipmentRepository.findById(shipmentId)

                    .orElseThrow(this::shipmentNotFound);

        Long orderId =
                existingShipment.getOrder().getId();

        // ======================================
        // LOCK ORDER FIRST
        // ======================================

        Order order = orderRepository

                .findByIdForUpdate(orderId)

                .orElseThrow(() -> new ApiException(

                    HttpStatus.NOT_FOUND,

                    "ORDER_NOT_FOUND",

                    "Siparis bulunamadi"
                ));

        // ======================================
        // LOCK SHIPMENT SECOND
        // ======================================

        Shipment shipment = shipmentRepository

                .findByIdForUpdate(shipmentId)

                .orElseThrow(this::shipmentNotFound);

        entityManager.refresh(

            shipment,

            LockModeType.PESSIMISTIC_WRITE
        );

        ShipmentStatus targetStatus =
                request.status();

        if (targetStatus == null) {

            throw conflict(

                "SHIPMENT_STATUS_REQUIRED",

                "Kargo durumu zorunludur"
            );
        }

        // ======================================
        // IDEMPOTENT UPDATE
        // ======================================

        if (shipment.getStatus() == targetStatus) {

            return queryService.buildResponse(
                    shipment
            );
        }

        // ======================================
        // VALIDATE BUSINESS RULES
        // ======================================

        validateStatusUpdate(

            order,

            shipment,

            targetStatus
        );

        String description =
                normalizeNullable(
                    request.description()
                );

        String location =
                normalizeNullable(
                    request.location()
                );

        // ======================================
        // SYNCHRONIZE ORDER AND SHIPMENT
        // ======================================

        syncService.syncFromShipment(

            order,

            shipment,

            targetStatus,

            description,

            location,

            admin
        );

        return queryService.buildResponse(
                shipment
        );
    }

    // ==========================================
    // BUSINESS VALIDATION
    // ==========================================

    private void validateStatusUpdate(

            Order order,

            Shipment shipment,

            ShipmentStatus targetStatus
    ) {

        if (targetStatus == ShipmentStatus.PENDING

                || targetStatus
                    == ShipmentStatus.CANCELLED) {

            throw conflict(

                "SHIPMENT_STATUS_NOT_ALLOWED",

                "Bu kargo durumu manuel olarak "
                    + "degistirilemez"
            );
        }

        if (order.getStatus()
                    == OrderStatus.PENDING_PAYMENT

                || order.getStatus()
                    == OrderStatus.CANCELLED

                || order.getStatus()
                    == OrderStatus.EXPIRED) {

            throw conflict(

                "ORDER_NOT_READY_FOR_SHIPMENT",

                "Siparis kargo islemlerine uygun degil"
            );
        }

        if (order.getStockStatus()
                != OrderStockStatus.COMMITTED) {

            throw conflict(

                "ORDER_STOCK_NOT_COMMITTED",

                "Siparis stok islemleri tamamlanmamis"
            );
        }

        // Before dispatch, full payment is required.

        if (!shipment.hasBeenShipped()

                && order.getPaymentStatus()
                    != PaymentStatus.PAID) {

            throw conflict(

                "ORDER_NOT_PAID",

                "Odemesi tamamlanmayan siparis "
                    + "kargoya verilemez"
            );
        }

        if (targetStatus == ShipmentStatus.IN_TRANSIT

                || targetStatus
                    == ShipmentStatus.OUT_FOR_DELIVERY

                || targetStatus
                    == ShipmentStatus.DELIVERY_FAILED

                || targetStatus
                    == ShipmentStatus.RETURNING

                || targetStatus
                    == ShipmentStatus.RETURNED) {

            if (order.getStatus()
                    != OrderStatus.SHIPPED) {

                throw conflict(

                    "ORDER_NOT_SHIPPED",

                    "Siparis henuz kargoya verilmemis"
                );
            }
        }
    }

    // ==========================================
    // FIND ACTIVE ADMIN
    // ==========================================

    private User findActiveAdmin(Long adminId) {

        User admin = userRepository

                .findByIdForUpdate(adminId)

                .orElseThrow(this::accessDenied);

        if (!admin.isActive()

                || admin.getRole() != UserRole.ADMIN) {

            throw accessDenied();
        }

        return admin;
    }

    // ==========================================
    // HELPERS
    // ==========================================

    private String normalizeNullable(String value) {

        return value == null || value.isBlank()

                ? null

                : value.trim();
    }

    private ApiException shipmentNotFound() {

        return new ApiException(

            HttpStatus.NOT_FOUND,

            "SHIPMENT_NOT_FOUND",

            "Kargo kaydi bulunamadi"
        );
    }

    private ApiException accessDenied() {

        return new ApiException(

            HttpStatus.FORBIDDEN,

            "ACCESS_DENIED",

            "Bu islem icin yetkiniz bulunmuyor"
        );
    }

    private ApiException conflict(

            String code,

            String message
    ) {

        return new ApiException(

            HttpStatus.CONFLICT,

            code,

            message
        );
    }
}