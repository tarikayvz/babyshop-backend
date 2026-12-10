package babyshop.service;

import java.time.Instant;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import babyshop.entity.Order;
import babyshop.entity.User;

import babyshop.enums.OrderStatus;
import babyshop.enums.PaymentStatus;
import babyshop.enums.OrderStockStatus;
import babyshop.enums.UserRole;

import babyshop.dto.order.OrderResponse;

import babyshop.exception.ApiException;

import babyshop.repository.OrderRepository;
import babyshop.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class OrderStatusService {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final OrderRepository orderRepository;

    private final UserRepository userRepository;

    private final OrderStateMachine stateMachine;

    private final OrderStockService stockService;

    private final OrderStatusHistoryService historyService;

    private final OrderQueryService queryService;

    private final ShipmentOrderSyncService shipmentSyncService;
    
    private final PromotionUsageService promotionUsageService;

    // ==========================================
    // ADMIN ALLOWED STATUSES
    // ==========================================

    private static final Set<OrderStatus>
            ADMIN_ALLOWED_STATUSES = Set.of(

        OrderStatus.PREPARING,

        OrderStatus.READY_TO_SHIP,

        OrderStatus.SHIPPED,

        OrderStatus.DELIVERED
    );

    // ==========================================
    // CUSTOMER CANCEL ORDER
    // ==========================================

    @Transactional
    public OrderResponse cancelCustomerOrder(

            Long userId,

            Long orderId,

            String reason
    ) {

        User customer = findActiveUser(

            userId,

            UserRole.CUSTOMER
        );

        Order order = lockOrder(orderId);

        if (!order.getUser().getId().equals(userId)) {

            throw orderNotFound();
        }

        cancelOrder(

            order,

            reason,

            customer
        );

        return queryService.buildResponse(order);
    }

    // ==========================================
    // ADMIN CANCEL ORDER
    // ==========================================

    @Transactional
    public OrderResponse cancelAdminOrder(

            Long adminId,

            Long orderId,

            String reason
    ) {

        User admin = findActiveUser(

            adminId,

            UserRole.ADMIN
        );

        Order order = lockOrder(orderId);

        cancelOrder(

            order,

            reason,

            admin
        );

        return queryService.buildResponse(order);
    }

    // ==========================================
    // CANCEL ORDER
    // ==========================================

    private void cancelOrder(

            Order order,

            String reason,

            User changedBy
    ) {

        if (order.getStatus()
                == OrderStatus.CANCELLED) {

            return;
        }

        // Paid order cancellation requires refund.

        if (order.getPaymentStatus()
                    != PaymentStatus.PENDING

                && order.getPaymentStatus()
                    != PaymentStatus.FAILED) {

            throw conflict(

                "ORDER_REFUND_REQUIRED",

                "Odemesi alinan siparis icin "
                    + "para iadesi gereklidir"
            );
        }

        stateMachine.validateTransition(

            order.getStatus(),

            OrderStatus.CANCELLED
        );

        String normalizedReason =
                validateReason(reason);

        OrderStatus previousStatus =
                order.getStatus();

        order.setStatus(
                OrderStatus.CANCELLED
        );

        order.setCancellationReason(
                normalizedReason
        );

        order.setCancelledAt(
                Instant.now()
        );

        orderRepository.save(order);

        // ======================================
        // CANCEL SHIPMENT
        // ======================================

        shipmentSyncService.syncFromOrder(

            order,

            normalizedReason,

            changedBy
        );

        // ======================================
        // RELEASE RESERVED STOCK
        // ======================================

        stockService.releaseStock(
                order.getId()
        );

        promotionUsageService.release(order, normalizedReason);

        // ======================================
        // RECORD ORDER HISTORY
        // ======================================

        historyService.record(

            order,

            previousStatus,

            OrderStatus.CANCELLED,

            normalizedReason,

            changedBy
        );
    }

    // ==========================================
    // ADMIN UPDATE STATUS
    // ==========================================

    @Transactional
    public OrderResponse updateAdminStatus(

            Long adminId,

            Long orderId,

            OrderStatus targetStatus,

            String reason
    ) {

        User admin = findActiveUser(

            adminId,

            UserRole.ADMIN
        );

        if (targetStatus == null

                || !ADMIN_ALLOWED_STATUSES
                    .contains(targetStatus)) {

            throw conflict(

                "ADMIN_STATUS_NOT_ALLOWED",

                "Bu siparis durumu manuel olarak "
                    + "degistirilemez"
            );
        }

        Order order = lockOrder(orderId);

        if (order.getStatus() == targetStatus) {

            return queryService.buildResponse(order);
        }

        if (order.getStockStatus()
                != OrderStockStatus.COMMITTED) {

            throw conflict(

                "ORDER_STOCK_NOT_COMMITTED",

                "Siparis stok islemleri tamamlanmamis"
            );
        }

        if (order.getStatus() != OrderStatus.SHIPPED

                && order.getPaymentStatus()
                    != PaymentStatus.PAID) {

            throw conflict(

                "ORDER_NOT_PAID",

                "Odemesi tamamlanmayan siparis "
                    + "isleme alinamaz"
            );
        }

        OrderStatus previousStatus =
                order.getStatus();

        stateMachine.validateTransition(

            previousStatus,

            targetStatus
        );

        String normalizedReason =
                normalizeOptionalReason(reason);

        order.setStatus(targetStatus);

        orderRepository.save(order);

        // ======================================
        // SYNCHRONIZE SHIPMENT
        // ======================================

        shipmentSyncService.syncFromOrder(

            order,

            normalizedReason,

            admin
        );

        // ======================================
        // RECORD ORDER HISTORY
        // ======================================

        historyService.record(

            order,

            previousStatus,

            targetStatus,

            normalizedReason,

            admin
        );

        return queryService.buildResponse(order);
    }

    // ==========================================
    // CONFIRM VERIFIED PAYMENT
    // ==========================================

    @Transactional
    public void confirmVerifiedPayment(Long orderId) {

        Order order = lockOrder(orderId);

        // Prevent duplicate payment confirmation.

        if (order.getPaymentStatus()
                    == PaymentStatus.PAID

                && order.getStockStatus()
                    == OrderStockStatus.COMMITTED) {

            return;
        }

        if (order.getStatus()
                    != OrderStatus.PENDING_PAYMENT

                || order.getPaymentStatus()
                    != PaymentStatus.PENDING

                || order.getStockStatus()
                    != OrderStockStatus.RESERVED) {

            throw conflict(

                "PAYMENT_CONFIRMATION_NOT_ALLOWED",

                "Siparis odeme onayina uygun degil"
            );
        }

        if (order.isPaymentExpired()) {

            throw conflict(

                "ORDER_PAYMENT_EXPIRED",

                "Siparis odeme suresi dolmus"
            );
        }

        stateMachine.validateTransition(

            order.getStatus(),

            OrderStatus.CONFIRMED
        );

        OrderStatus previousStatus =
                order.getStatus();

        order.setPaymentStatus(
                PaymentStatus.PAID
        );

        order.setStatus(
                OrderStatus.CONFIRMED
        );

        order.setPaidAt(
                Instant.now()
        );

        orderRepository.save(order);

        // Stock was already deducted.

        stockService.commitStock(
                order.getId()
        );

        promotionUsageService.consume(order);

        historyService.record(

            order,

            previousStatus,

            OrderStatus.CONFIRMED,

            "Odeme dogrulandi",

            null
        );

        // Shipment remains PENDING until preparation.
    }

    // ==========================================
    // EXPIRE UNPAID ORDER
    // ==========================================

    @Transactional
    public boolean expireOrder(Long orderId) {

        Order order = lockOrder(orderId);

        if (order.getStatus()
                != OrderStatus.PENDING_PAYMENT) {

            return false;
        }

        if (order.getPaymentStatus()
                    != PaymentStatus.PENDING

                && order.getPaymentStatus()
                    != PaymentStatus.FAILED) {

            return false;
        }

        if (!order.isPaymentExpired()) {

            return false;
        }

        stateMachine.validateTransition(

            order.getStatus(),

            OrderStatus.EXPIRED
        );

        OrderStatus previousStatus =
                order.getStatus();

        order.setStatus(
                OrderStatus.EXPIRED
        );

        order.setCancellationReason(
                "Odeme suresi doldu"
        );

        orderRepository.save(order);

        // ======================================
        // CANCEL SHIPMENT
        // ======================================

        shipmentSyncService.syncFromOrder(

            order,

            "Odeme suresi doldu",

            null
        );

        // ======================================
        // RELEASE RESERVED STOCK
        // ======================================

        stockService.releaseStock(
                order.getId()
        );

        promotionUsageService.release(order, "Odeme suresi doldu");

        // ======================================
        // RECORD ORDER HISTORY
        // ======================================

        historyService.record(

            order,

            previousStatus,

            OrderStatus.EXPIRED,

            "Odeme suresi doldu. "
                + "Stok rezervasyonu kaldirildi.",

            null
        );

        return true;
    }

    // ==========================================
    // LOCK ORDER
    // ==========================================

    private Order lockOrder(Long orderId) {

        return orderRepository

                .findByIdForUpdate(orderId)

                .orElseThrow(this::orderNotFound);
    }

    // ==========================================
    // FIND ACTIVE USER
    // ==========================================

    private User findActiveUser(

            Long userId,

            UserRole requiredRole
    ) {

        User user = userRepository

                .findByIdForUpdate(userId)

                .orElseThrow(() ->

                    new ApiException(

                        HttpStatus.UNAUTHORIZED,

                        "USER_NOT_FOUND",

                        "Kullanici bulunamadi"
                    )
                );

        if (!user.isActive()

                || user.getRole() != requiredRole) {

            throw new ApiException(

                HttpStatus.FORBIDDEN,

                "ACCESS_DENIED",

                "Bu islem icin yetkiniz bulunmuyor"
            );
        }

        return user;
    }

    // ==========================================
    // VALIDATE REASON
    // ==========================================

    private String validateReason(String reason) {

        if (reason == null

                || reason.isBlank()

                || reason.trim().length() > 500) {

            throw new ApiException(

                HttpStatus.BAD_REQUEST,

                "INVALID_CANCELLATION_REASON",

                "Gecerli bir iptal nedeni zorunludur"
            );
        }

        return reason.trim();
    }

    private String normalizeOptionalReason(
            String reason
    ) {

        if (reason == null || reason.isBlank()) {

            return null;
        }

        return validateReason(reason);
    }

    // ==========================================
    // EXCEPTIONS
    // ==========================================

    private ApiException orderNotFound() {

        return new ApiException(

            HttpStatus.NOT_FOUND,

            "ORDER_NOT_FOUND",

            "Siparis bulunamadi"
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