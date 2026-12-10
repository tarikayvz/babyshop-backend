package babyshop.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import org.springframework.http.HttpStatus;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.entity.Order;
import babyshop.entity.Product;
import babyshop.entity.ProductVariant;

import babyshop.enums.OrderStatus;
import babyshop.enums.OrderStockStatus;
import babyshop.enums.PaymentStatus;
import babyshop.enums.StockMovementType;

import babyshop.exception.ApiException;

import babyshop.dto.order.OrderStockRequirement;

import babyshop.repository.OrderRepository;
import babyshop.repository.ProductRepository;
import babyshop.repository.ProductVariantRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class OrderStockService {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final OrderRepository orderRepository;

    private final ProductRepository productRepository;

    private final ProductVariantRepository variantRepository;

    private final OrderStockRequirementService
            requirementService;

    private final InventoryService inventoryService;

    private final CartProductValidationService
            productValidationService;

    private final EntityManager entityManager;

    // ==========================================
    // LOCKED STOCK ITEM
    // ==========================================

    private record LockedStockItem(

        Product product,

        ProductVariant variant,

        long quantity

    ) {
    }

    // ==========================================
    // RESERVE STOCK
    // ==========================================

    @Transactional(propagation = Propagation.MANDATORY)
    public void reserveStock(Long orderId) {

        Order order = lockOrder(orderId);

        // Already reserved: do not reserve again
        if (order.getStockStatus()
                == OrderStockStatus.RESERVED) {

            return;
        }

        if (order.getStockStatus()
                != OrderStockStatus.NOT_RESERVED

                || order.getStatus()
                    != OrderStatus.PENDING_PAYMENT

                || order.getPaymentStatus()
                    != PaymentStatus.PENDING

                || order.isPaymentExpired()) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "STOCK_RESERVATION_NOT_ALLOWED",

                "Bu siparis icin stok ayrilamaz"
            );
        }

        List<LockedStockItem> items =
                lockStockItems(orderId);

        // ======================================
        // VALIDATE ALL STOCK BEFORE UPDATING
        // ======================================

        for (LockedStockItem item : items) {

            productValidationService.validateProduct(
                item.product()
            );

            validateVariantForReservation(item);

            validateAvailableStock(item);
        }

        // ======================================
        // RESERVE ALL ITEMS
        // ======================================

        for (LockedStockItem item : items) {

            int previousQuantity =
                    getStockQuantity(item);

            int newQuantity =
                    previousQuantity
                        - Math.toIntExact(
                            item.quantity()
                        );

            updateStockQuantity(

                item,

                newQuantity
            );

            inventoryService.recordOrderStockMovement(

                item.product(),

                item.variant(),

                StockMovementType.ORDER_RESERVATION,

                previousQuantity,

                newQuantity,

                order.getId(),

                "Siparis icin stok rezervasyonu: "
                    + order.getOrderNumber()
            );
        }

        order.setStockStatus(
            OrderStockStatus.RESERVED
        );

        orderRepository.save(order);

        entityManager.flush();
    }

    // ==========================================
    // COMMIT RESERVED STOCK
    // ==========================================

    @Transactional(propagation = Propagation.MANDATORY)
    public void commitStock(Long orderId) {

        Order order = lockOrder(orderId);

        if (order.getStockStatus()
                == OrderStockStatus.COMMITTED) {

            return;
        }

        if (order.getStockStatus()
                != OrderStockStatus.RESERVED

                || order.getPaymentStatus()
                    != PaymentStatus.PAID

                || order.getStatus()
                    != OrderStatus.CONFIRMED) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "STOCK_COMMIT_NOT_ALLOWED",

                "Stok rezervasyonu satis olarak onaylanamaz"
            );
        }

        // Stock was already deducted during reservation.

        order.setStockStatus(
            OrderStockStatus.COMMITTED
        );

        orderRepository.save(order);

        entityManager.flush();
    }

    // ==========================================
    // RELEASE STOCK
    // ==========================================

    @Transactional(propagation = Propagation.MANDATORY)
    public void releaseStock(Long orderId) {

        Order order = lockOrder(orderId);

        // Prevent duplicate stock release
        if (order.getStockStatus()
                == OrderStockStatus.RELEASED) {

            return;
        }

        if (order.getStatus()
                != OrderStatus.CANCELLED

                && order.getStatus()
                    != OrderStatus.EXPIRED) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "STOCK_RELEASE_NOT_ALLOWED",

                "Siparis stok iadesine uygun degil"
            );
        }

        if (order.getStockStatus()
                == OrderStockStatus.NOT_RESERVED) {

            return;
        }

        if (order.getStockStatus()
                != OrderStockStatus.RESERVED

                && order.getStockStatus()
                    != OrderStockStatus.COMMITTED) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "INVALID_ORDER_STOCK_STATUS",

                "Gecersiz siparis stok durumu"
            );
        }

        List<LockedStockItem> items =
                lockStockItems(orderId);

        // ======================================
        // VALIDATE ALL STOCK ADDITIONS
        // ======================================

        for (LockedStockItem item : items) {

            long newQuantity =
                    (long) getStockQuantity(item)
                        + item.quantity();

            if (newQuantity > Integer.MAX_VALUE) {

                throw new ApiException(

                    HttpStatus.CONFLICT,

                    "STOCK_LIMIT_EXCEEDED",

                    "Stok miktari izin verilen siniri asiyor"
                );
            }
        }

        // ======================================
        // RELEASE ALL ITEMS
        // ======================================

        for (LockedStockItem item : items) {

            int previousQuantity =
                    getStockQuantity(item);

            int newQuantity =
                    Math.toIntExact(

                        (long) previousQuantity
                            + item.quantity()
                    );

            updateStockQuantity(

                item,

                newQuantity
            );

            inventoryService.recordOrderStockMovement(

                item.product(),

                item.variant(),

                StockMovementType.ORDER_RELEASE,

                previousQuantity,

                newQuantity,

                order.getId(),

                "Siparis stok iadesi: "
                    + order.getOrderNumber()
            );
        }

        order.setStockStatus(
            OrderStockStatus.RELEASED
        );

        orderRepository.save(order);

        entityManager.flush();
    }

    // ==========================================
    // LOCK ORDER
    // ==========================================

    private Order lockOrder(Long orderId) {

        return orderRepository.findByIdForUpdate(
                    orderId
                )

                .orElseThrow(() ->
                    new ApiException(

                        HttpStatus.NOT_FOUND,

                        "ORDER_NOT_FOUND",

                        "Siparis bulunamadi"
                    )
                );
    }

    // ==========================================
    // LOCK STOCK ITEMS
    // ==========================================

    private List<LockedStockItem> lockStockItems(
            Long orderId) {

        List<OrderStockRequirement> requirements =
                requirementService.calculate(orderId);

        Map<Long, Product> lockedProducts =
                new LinkedHashMap<>();

        List<LockedStockItem> result =
                new ArrayList<>();

        // ======================================
        // LOCK ALL PRODUCTS FIRST
        // ======================================

        for (OrderStockRequirement requirement
                : requirements) {

            Long productId =
                    requirement.productId();

            if (lockedProducts.containsKey(productId)) {

                continue;
            }

            Product product =
                    productRepository
                        .findByIdForUpdate(productId)

                        .orElseThrow(() ->
                            new ApiException(

                                HttpStatus.NOT_FOUND,

                                "PRODUCT_NOT_FOUND",

                                "Siparis urunu bulunamadi"
                            )
                        );

            // Refresh potentially cached entity state
            entityManager.refresh(

                product,

                LockModeType.PESSIMISTIC_WRITE
            );

            lockedProducts.put(

                productId,

                product
            );
        }

        // ======================================
        // LOCK VARIANTS
        // ======================================

        for (OrderStockRequirement requirement
                : requirements) {

            Product product =
                    lockedProducts.get(
                        requirement.productId()
                    );

            ProductVariant variant = null;

            if (requirement.variantId() != null) {

                variant = variantRepository

                    .findByIdAndProductIdForUpdate(

                        requirement.variantId(),

                        requirement.productId()
                    )

                    .orElseThrow(() ->
                        new ApiException(

                            HttpStatus.NOT_FOUND,

                            "VARIANT_NOT_FOUND",

                            "Siparis varyanti bulunamadi"
                        )
                    );

                entityManager.refresh(

                    variant,

                    LockModeType.PESSIMISTIC_WRITE
                );
            }

            result.add(
                new LockedStockItem(

                    product,

                    variant,

                    requirement.quantity()
                )
            );
        }

        return result;
    }

    // ==========================================
    // VALIDATE VARIANT
    // ==========================================

    private void validateVariantForReservation(
            LockedStockItem item) {

        Product product = item.product();

        ProductVariant variant = item.variant();

        if (product.isHasVariants()) {

            if (variant == null || !variant.isActive()) {

                throw new ApiException(

                    HttpStatus.CONFLICT,

                    "VARIANT_NOT_AVAILABLE",

                    "Urun varyanti satis icin uygun degil"
                );
            }

        } else if (variant != null) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "INVALID_PRODUCT_VARIANT",

                "Urun varyant bilgisi gecersiz"
            );
        }
    }

    // ==========================================
    // VALIDATE AVAILABLE STOCK
    // ==========================================

    private void validateAvailableStock(
            LockedStockItem item) {

        int availableQuantity =
                getStockQuantity(item);

        if (item.quantity() > availableQuantity) {

            String sku = item.variant() != null

                    ? item.variant().getSku()

                    : item.product().getSku();

            throw new ApiException(

                HttpStatus.CONFLICT,

                "INSUFFICIENT_STOCK",

                "Yetersiz stok. SKU: " + sku

                    + ", gerekli: " + item.quantity()

                    + ", mevcut: " + availableQuantity
            );
        }
    }

    // ==========================================
    // GET STOCK QUANTITY
    // ==========================================

    private int getStockQuantity(
            LockedStockItem item) {

        if (item.variant() != null) {

            return item.variant().getStockQuantity();
        }

        return item.product().getStockQuantity();
    }

    // ==========================================
    // UPDATE STOCK QUANTITY
    // ==========================================

    private void updateStockQuantity(

            LockedStockItem item,

            int newQuantity) {

        if (newQuantity < 0) {

            throw new IllegalStateException(
                "Stok miktari negatif olamaz"
            );
        }

        if (item.variant() != null) {

            item.variant().setStockQuantity(
                newQuantity
            );

            variantRepository.save(
                item.variant()
            );

        } else {

            item.product().setStockQuantity(
                newQuantity
            );

            productRepository.save(
                item.product()
            );
        }
    }
}