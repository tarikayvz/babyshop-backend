package babyshop.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.entity.OrderItem;
import babyshop.entity.OrderItemComponent;

import babyshop.enums.CartItemType;

import babyshop.dto.order.OrderStockRequirement;

import babyshop.repository.OrderItemRepository;
import babyshop.repository.OrderItemComponentRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class OrderStockRequirementService {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final OrderItemRepository itemRepository;

    private final OrderItemComponentRepository componentRepository;

    // ==========================================
    // STOCK KEY
    // ==========================================

    private record StockKey(

        Long productId,

        Long variantId

    ) {
    }

    // ==========================================
    // CALCULATE REQUIREMENTS
    // ==========================================

    @Transactional(propagation = Propagation.MANDATORY)
    public List<OrderStockRequirement> calculate(
            Long orderId) {

        List<OrderItem> items =
                itemRepository.findByOrderIdOrderByIdAsc(
                    orderId
                );

        if (items.isEmpty()) {

            throw new IllegalStateException(
                "Siparis kalemleri bulunamadi"
            );
        }

        List<OrderItemComponent> components =
                componentRepository
                    .findByOrderItem_Order_IdOrderByIdAsc(
                        orderId
                    );

        Map<StockKey, Long> requirements =
                new HashMap<>();

        // ======================================
        // NORMAL PRODUCTS
        // ======================================

        for (OrderItem item : items) {

            if (item.getItemType()
                    != CartItemType.PRODUCT) {

                continue;
            }

            Long productId =
                    item.getProduct().getId();

            Long variantId =
                    item.getVariant() != null
                        ? item.getVariant().getId()
                        : null;

            addRequirement(

                requirements,

                productId,

                variantId,

                item.getQuantity()
            );
        }

        // ======================================
        // GIFT BOX COMPONENTS
        // ======================================

        for (OrderItemComponent component : components) {

            Long productId =
                    component.getProduct().getId();

            Long variantId =
                    component.getVariant() != null
                        ? component.getVariant().getId()
                        : null;

            addRequirement(

                requirements,

                productId,

                variantId,

                component.getTotalQuantity()
            );
        }

        // ======================================
        // CONVERT TO RESPONSE
        // ======================================

        List<OrderStockRequirement> result =
                new ArrayList<>();

        requirements.forEach((key, quantity) -> {

            result.add(
                new OrderStockRequirement(

                    key.productId(),

                    key.variantId(),

                    quantity
                )
            );
        });

        // ======================================
        // DETERMINISTIC LOCK ORDER
        // ======================================

        result.sort(

            Comparator.comparing(
                OrderStockRequirement::productId
            )

            .thenComparing(

                OrderStockRequirement::variantId,

                Comparator.nullsFirst(
                    Comparator.naturalOrder()
                )
            )
        );

        if (result.isEmpty()) {

            throw new IllegalStateException(
                "Siparis stok gereksinimleri bulunamadi"
            );
        }

        return result;
    }

    // ==========================================
    // MERGE REQUIREMENTS
    // ==========================================

    private void addRequirement(

            Map<StockKey, Long> requirements,

            Long productId,

            Long variantId,

            long quantity) {

        if (productId == null || quantity <= 0) {

            throw new IllegalStateException(
                "Gecersiz siparis stok gereksinimi"
            );
        }

        StockKey key = new StockKey(

            productId,

            variantId
        );

        requirements.merge(

            key,

            quantity,

            Math::addExact
        );
    }
}