package babyshop.service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.cart.CartIssueResponse;
import babyshop.dto.inventory.StockRequirement;

import babyshop.entity.Cart;
import babyshop.entity.CartItem;
import babyshop.entity.CartItemComponent;
import babyshop.entity.GiftBoxItem;
import babyshop.entity.Product;
import babyshop.entity.ProductVariant;

import babyshop.exception.ApiException;

import babyshop.repository.CartItemRepository;
import babyshop.repository.CartItemComponentRepository;
import babyshop.repository.GiftBoxItemRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CartStockValidationService {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final CartItemRepository cartItemRepository;

    private final CartItemComponentRepository
            componentRepository;

    private final GiftBoxItemRepository
            giftBoxItemRepository;

    // ==========================================
    // STOCK KEY
    // ==========================================

    private record StockKey(

        Long productId,

        Long variantId

    ) {}

    // ==========================================
    // CALCULATE STOCK REQUIREMENTS
    // ==========================================

    @Transactional(propagation = Propagation.MANDATORY)
    public List<StockRequirement>
            calculateRequirements(Cart cart) {

        List<CartItem> items = cartItemRepository

                .findByCartIdOrderByCreatedAtAscIdAsc(

                    cart.getId()
                );

        Map<StockKey, StockRequirement> requirements =

                new LinkedHashMap<>();

        for (CartItem item : items) {

            switch (item.getItemType()) {

                case PRODUCT ->

                    collectProductRequirement(

                        item,

                        requirements
                    );

                case GIFT_BOX ->

                    collectGiftBoxRequirements(

                        item,

                        requirements
                    );

                case CUSTOM_GIFT_BOX ->

                    collectCustomGiftBoxRequirements(

                        item,

                        requirements
                    );
            }
        }

        return List.copyOf(requirements.values());
    }

    // ==========================================
    // NORMAL PRODUCT REQUIREMENT
    // ==========================================

    private void collectProductRequirement(

            CartItem item,

            Map<StockKey, StockRequirement> requirements) {

        addRequirement(

            requirements,

            item.getProduct(),

            item.getVariant(),

            item.getQuantity()
        );
    }

    // ==========================================
    // READY GIFT BOX REQUIREMENTS
    // ==========================================

    private void collectGiftBoxRequirements(

            CartItem cartItem,

            Map<StockKey, StockRequirement> requirements) {

        List<GiftBoxItem> items = giftBoxItemRepository

                .findByGiftBoxIdOrderBySortOrderAscIdAsc(

                    cartItem.getGiftBox().getId()
                );

        for (GiftBoxItem item : items) {

            long requiredQuantity =

                    (long) item.getQuantity()

                    * cartItem.getQuantity();

            addRequirement(

                requirements,

                item.getProduct(),

                item.getVariant(),

                requiredQuantity
            );
        }
    }

    // ==========================================
    // CUSTOM GIFT BOX REQUIREMENTS
    // ==========================================

    private void collectCustomGiftBoxRequirements(

            CartItem cartItem,

            Map<StockKey, StockRequirement> requirements) {

        List<CartItemComponent> components =

                componentRepository

                    .findByCartItemIdOrderByIdAsc(

                        cartItem.getId()
                    );

        for (CartItemComponent component : components) {

            long requiredQuantity =

                    (long) component.getQuantity()

                    * cartItem.getQuantity();

            addRequirement(

                requirements,

                component.getProduct(),

                component.getVariant(),

                requiredQuantity
            );
        }
    }

    // ==========================================
    // MERGE STOCK REQUIREMENT
    // ==========================================

    private void addRequirement(

            Map<StockKey, StockRequirement> requirements,

            Product product,

            ProductVariant variant,

            long quantity) {

        Long variantId = variant != null

                ? variant.getId()

                : null;

        StockKey key = new StockKey(

                product.getId(),

                variantId
        );

        int availableStock = variant != null

                ? variant.getStockQuantity()

                : product.getStockQuantity();

        String sku = variant != null

                ? variant.getSku()

                : product.getSku();

        StockRequirement previous = requirements.get(key);

        long totalQuantity = previous != null

                ? previous.requiredQuantity() + quantity

                : quantity;

        StockRequirement requirement =

                new StockRequirement(

                    product.getId(),

                    variantId,

                    product.getName(),

                    sku,

                    totalQuantity,

                    availableStock
                );

        requirements.put(key, requirement);
    }

    // ==========================================
    // FIND STOCK ISSUES
    // ==========================================

    @Transactional(propagation = Propagation.MANDATORY)
    public List<CartIssueResponse> getStockIssues(Cart cart) {

        List<StockRequirement> requirements =

                calculateRequirements(cart);

        List<CartIssueResponse> issues = new ArrayList<>();

        for (StockRequirement requirement : requirements) {

            if (requirement.sufficient()) {

                continue;
            }

            issues.add(

                new CartIssueResponse(

                    "INSUFFICIENT_STOCK",

                    buildStockErrorMessage(requirement),

                    null,

                    requirement.productId(),

                    requirement.variantId(),

                    requirement.requiredQuantity(),

                    (long) requirement.availableQuantity()
                )
            );
        }

        return List.copyOf(issues);
    }

    // ==========================================
    // STRICT STOCK VALIDATION
    // ==========================================

    @Transactional(propagation = Propagation.MANDATORY)
    public void validateCartStock(Cart cart) {

        List<StockRequirement> requirements =

                calculateRequirements(cart);

        for (StockRequirement requirement : requirements) {

            if (!requirement.sufficient()) {

                throw new ApiException(

                    HttpStatus.CONFLICT,

                    "INSUFFICIENT_STOCK",

                    buildStockErrorMessage(requirement)
                );
            }
        }
    }

    // ==========================================
    // ERROR MESSAGE
    // ==========================================

    private String buildStockErrorMessage(

            StockRequirement requirement) {

        return requirement.productName()

            + " (SKU: "

            + requirement.sku()

            + ") ürünü için toplam stok yetersiz. "

            + "Gereken: "

            + requirement.requiredQuantity()

            + ", Mevcut: "

            + requirement.availableQuantity()

            + ", Eksik: "

            + requirement.missingQuantity();
    }
}