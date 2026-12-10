package babyshop.service;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import babyshop.entity.OrderItem;
import babyshop.entity.OrderItemComponent;
import babyshop.entity.ReturnItem;
import babyshop.entity.Product;
import babyshop.entity.ProductVariant;

import babyshop.exception.ApiException;

import babyshop.repository.OrderItemComponentRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReturnStockRequirementService {

    private final OrderItemComponentRepository
            componentRepository;

    public List<StockRequirement> calculate(

            ReturnItem returnItem,
            int quantity) {

        if (quantity <= 0) {

            throw new ApiException(

                    HttpStatus.BAD_REQUEST,
                    "INVALID_RESTOCK_QUANTITY",
                    "Gecersiz stok iade miktari"
            );
        }

        OrderItem orderItem =
                returnItem.getOrderItem();

        Map<StockKey, Integer> requirements =
                new HashMap<>();

        switch (orderItem.getItemType()) {

            case PRODUCT -> addRequirement(

                    requirements,

                    orderItem.getProduct(),

                    orderItem.getVariant(),

                    quantity
            );

            case GIFT_BOX, CUSTOM_GIFT_BOX -> {

                List<OrderItemComponent> components =
                        componentRepository

                        .findByOrderItemIdInOrderByIdAsc(

                                List.of(orderItem.getId())
                        );

                if (components.isEmpty()) {

                    throw invalidSnapshot();
                }

                for (OrderItemComponent component
                        : components) {

                    if (component.getQuantityPerBox() <= 0) {

                        throw invalidSnapshot();
                    }

                    int componentQuantity =
                            Math.multiplyExact(

                                    quantity,

                                    component.getQuantityPerBox()
                            );

                    addRequirement(

                            requirements,

                            component.getProduct(),

                            component.getVariant(),

                            componentQuantity
                    );
                }
            }
        }

        if (requirements.isEmpty()) {

            throw invalidSnapshot();
        }

        return requirements.entrySet()

                .stream()

                .map(entry -> new StockRequirement(

                        entry.getKey().productId(),

                        entry.getKey().variantId(),

                        entry.getValue()
                ))

                .sorted(

                        Comparator.comparing(
                                StockRequirement::productId
                        )

                        .thenComparing(

                                StockRequirement::variantId,

                                Comparator.nullsFirst(
                                        Comparator.naturalOrder()
                                )
                        )
                )

                .toList();
    }

    private void addRequirement(

            Map<StockKey, Integer> requirements,

            Product product,

            ProductVariant variant,

            int quantity) {

        if (product == null || quantity <= 0) {

            throw invalidSnapshot();
        }

        if (variant != null

                && !variant.getProduct().getId()
                    .equals(product.getId())) {

            throw invalidSnapshot();
        }

        StockKey key = new StockKey(

                product.getId(),

                variant != null
                        ? variant.getId()
                        : null
        );

        requirements.merge(

                key,

                quantity,

                Math::addExact
        );
    }

    private ApiException invalidSnapshot() {

        return new ApiException(

                HttpStatus.CONFLICT,

                "INVALID_RETURN_STOCK_SNAPSHOT",

                "Siparis stok snapshot bilgisi gecersiz"
        );
    }

    private record StockKey(

            Long productId,

            Long variantId

    ) {
    }

    public record StockRequirement(

            Long productId,

            Long variantId,

            int quantity

    ) {
    }
}