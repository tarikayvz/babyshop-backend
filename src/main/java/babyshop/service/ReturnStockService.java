package babyshop.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.returns.AdminReturnResponse;
import babyshop.dto.returns.RestockReturnItemRequest;

import babyshop.entity.Product;
import babyshop.entity.ProductVariant;
import babyshop.entity.ReturnRequest;
import babyshop.entity.ReturnItem;
import babyshop.entity.User;

import babyshop.enums.ReturnStatus;
import babyshop.enums.ReturnHistorySource;
import babyshop.enums.StockMovementType;

import babyshop.exception.ApiException;

import babyshop.repository.ProductRepository;
import babyshop.repository.ProductVariantRepository;
import babyshop.repository.ReturnItemRepository;

import babyshop.service.ReturnStockRequirementService
        .StockRequirement;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReturnStockService {

    private final ReturnAccessService accessService;

    private final ReturnItemRepository itemRepository;

    private final ProductRepository productRepository;

    private final ProductVariantRepository variantRepository;

    private final ReturnStockRequirementService
            requirementService;

    private final InventoryService inventoryService;

    private final ReturnHistoryService historyService;

    private final ReturnQueryService queryService;

    private final EntityManager entityManager;

    // ==========================================
    // RESTOCK RETURN ITEM
    // ==========================================

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AdminReturnResponse restockItem(

            Long adminId,
            Long returnId,
            Long returnItemId,
            RestockReturnItemRequest request) {

        User admin =
                accessService.lockActiveAdmin(adminId);

        ReturnRequest returnRequest =
                accessService.lockAdminReturn(returnId);

        validateReturnStatus(returnRequest);

        ReturnItem item = itemRepository

                .findByIdAndReturnRequestIdForUpdate(

                        returnItemId,
                        returnId
                )

                .orElseThrow(() -> new ApiException(

                        HttpStatus.NOT_FOUND,

                        "RETURN_ITEM_NOT_FOUND",

                        "Iade kalemi bulunamadi"
                ));

        if (!item.isRestockable()) {

            throw conflict(

                    "RETURN_ITEM_NOT_RESTOCKABLE",

                    "Urun stok iadesine uygun degil"
            );
        }

        int quantity = validateQuantity(

                item,
                request.quantity()
        );

        List<StockRequirement> requirements =
                requirementService.calculate(

                        item,
                        quantity
                );

        Map<Long, Product> products =
                lockProducts(requirements);

        Map<Long, ProductVariant> variants =
                lockVariants(requirements);

        String reason =

                "Iade: "
                + returnRequest.getReturnNumber()
                + ", kalem: "
                + item.getId();

        if (request.reason() != null
                && !request.reason().isBlank()) {

            reason += " - " + request.reason().trim();
        }

        if (reason.length() > 500) {

            reason = reason.substring(0, 500);
        }

        for (StockRequirement requirement
                : requirements) {

            Product product = products.get(
                    requirement.productId()
            );

            ProductVariant variant =
                    requirement.variantId() == null

                    ? null

                    : variants.get(
                            requirement.variantId()
                    );

            increaseStock(

                    product,

                    variant,

                    requirement.quantity(),

                    returnRequest.getOrder().getId(),

                    reason
            );
        }

        item.setRestockedQuantity(

                Math.addExact(

                        item.getRestockedQuantity(),

                        quantity
                )
        );

        itemRepository.saveAndFlush(item);

        historyService.record(

                returnRequest,

                returnRequest.getStatus(),

                returnRequest.getStatus(),

                "Urun stok iadesi tamamlandi. Miktar: "
                        + quantity,

                ReturnHistorySource.ADMIN,

                admin
        );

        return queryService.getAdminReturn(returnId);
    }

    // ==========================================
    // PRODUCT LOCKING
    // ==========================================

    private Map<Long, Product> lockProducts(
            List<StockRequirement> requirements) {

        Map<Long, Product> products =
                new HashMap<>();

        List<Long> productIds = requirements

                .stream()

                .map(StockRequirement::productId)

                .distinct()

                .sorted()

                .toList();

        for (Long productId : productIds) {

            Product product = productRepository

                    .findByIdForUpdate(productId)

                    .orElseThrow(() -> conflict(

                            "RESTOCK_PRODUCT_NOT_FOUND",

                            "Stok iadesi yapilacak urun bulunamadi"
                    ));

            entityManager.refresh(

                    product,

                    LockModeType.PESSIMISTIC_WRITE
            );

            products.put(productId, product);
        }

        return products;
    }

    // ==========================================
    // VARIANT LOCKING
    // ==========================================

    private Map<Long, ProductVariant> lockVariants(
            List<StockRequirement> requirements) {

        Map<Long, ProductVariant> variants =
                new HashMap<>();

        List<Long> variantIds = requirements

                .stream()

                .map(StockRequirement::variantId)

                .filter(Objects::nonNull)

                .distinct()

                .sorted()

                .toList();

        for (Long variantId : variantIds) {

            StockRequirement requirement = requirements

                    .stream()

                    .filter(value -> variantId.equals(
                            value.variantId()
                    ))

                    .findFirst()

                    .orElseThrow();

            ProductVariant variant = variantRepository

                    .findByIdAndProductIdForUpdate(

                            variantId,

                            requirement.productId()
                    )

                    .orElseThrow(() -> conflict(

                            "RESTOCK_VARIANT_NOT_FOUND",

                            "Stok iadesi yapilacak varyant bulunamadi"
                    ));

            entityManager.refresh(

                    variant,

                    LockModeType.PESSIMISTIC_WRITE
            );

            variants.put(variantId, variant);
        }

        return variants;
    }

    // ==========================================
    // STOCK UPDATE
    // ==========================================

    private void increaseStock(

            Product product,

            ProductVariant variant,

            int quantity,

            Long orderId,

            String reason) {

        int previousStock;

        int newStock;

        if (variant != null) {

            previousStock =
                    variant.getStockQuantity();

            newStock = safeAdd(
                    previousStock,
                    quantity
            );

            variant.setStockQuantity(newStock);

            variantRepository.save(variant);

        } else {

            previousStock =
                    product.getStockQuantity();

            newStock = safeAdd(

                    previousStock,

                    quantity
            );

            product.setStockQuantity(newStock);

            productRepository.save(product);
        }

        inventoryService.recordOrderStockMovement(

                product,

                variant,

                StockMovementType.ORDER_RETURN,

                previousStock,

                newStock,

                orderId,

                reason
        );
    }

    // ==========================================
    // VALIDATION
    // ==========================================

    private void validateReturnStatus(
            ReturnRequest request) {

        switch (request.getStatus()) {

            case REFUND_PENDING,
                 REFUNDED,
                 EXCHANGE_PENDING,
                 EXCHANGED,
                 COMPLETED -> {

                // Stok iadesine izin verilir.
            }

            default -> throw conflict(

                    "RETURN_STATUS_NOT_RESTOCKABLE",

                    "Iade durumu stok iadesine uygun degil"
            );
        }
    }

    private int validateQuantity(

            ReturnItem item,
            Integer quantity) {

        if (quantity == null || quantity <= 0) {

            throw new ApiException(

                    HttpStatus.BAD_REQUEST,

                    "INVALID_RESTOCK_QUANTITY",

                    "Stok iade miktari gecersiz"
            );
        }

        if (quantity
                > item.getRemainingRestockQuantity()) {

            throw conflict(

                    "RESTOCK_QUANTITY_EXCEEDED",

                    "Stok iade miktari asildi"
            );
        }

        return quantity;
    }

    private int safeAdd(int current, int quantity) {

        try {

            return Math.addExact(
                    current,
                    quantity
            );

        } catch (ArithmeticException exception) {

            throw conflict(

                    "STOCK_QUANTITY_OVERFLOW",

                    "Stok miktari maksimum degeri asti"
            );
        }
    }

    private ApiException conflict(

            String code,

            String message) {

        return new ApiException(

                HttpStatus.CONFLICT,

                code,

                message
        );
    }
}