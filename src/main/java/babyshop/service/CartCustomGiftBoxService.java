package babyshop.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.cart.AddCustomGiftBoxToCartRequest;
import babyshop.dto.cart.UpdateCustomGiftBoxRequest;

import babyshop.dto.customgiftbox.CustomGiftBoxCalculateRequest;
import babyshop.dto.customgiftbox.CustomGiftBoxCalculateResponse;
import babyshop.dto.customgiftbox.CustomGiftBoxItemRequest;
import babyshop.dto.customgiftbox.CustomGiftBoxItemResponse;

import babyshop.entity.Cart;
import babyshop.entity.CartItem;
import babyshop.entity.CartItemComponent;

import babyshop.enums.CartItemType;

import babyshop.exception.ApiException;

import babyshop.repository.CartItemRepository;
import babyshop.repository.CartItemComponentRepository;
import babyshop.repository.ProductRepository;
import babyshop.repository.ProductVariantRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CartCustomGiftBoxService {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final CartAccessService cartAccessService;

    private final CartItemRepository cartItemRepository;

    private final CartItemComponentRepository
            componentRepository;

    private final ProductRepository productRepository;

    private final ProductVariantRepository variantRepository;

    private final CustomGiftBoxPricingService pricingService;

    // ==========================================
    // ADD CUSTOM GIFT BOX
    // ==========================================

    @Transactional(propagation = Propagation.MANDATORY)
    public Long addCustomGiftBox(

            Cart cart,

            AddCustomGiftBoxToCartRequest request) {

        validateQuantity(request.quantity());

        cartAccessService.validateCartCapacity(cart);

        CustomGiftBoxCalculateResponse calculation =

                calculateAndValidate(

                    request.items(),

                    request.quantity()
                );

        CartItem item = new CartItem();

        item.setCart(cart);

        item.setItemType(CartItemType.CUSTOM_GIFT_BOX);

        item.setQuantity(request.quantity());

        CartItem savedItem = cartItemRepository

                .saveAndFlush(item);

        saveComponents(savedItem, calculation.items());

        cartAccessService.touchCart(cart);

        return savedItem.getId();
    }

    // ==========================================
    // UPDATE CUSTOM GIFT BOX CONTENT
    // ==========================================

    @Transactional(propagation = Propagation.MANDATORY)
    public void updateComponents(

            Cart cart,

            CartItem item,

            UpdateCustomGiftBoxRequest request) {

        validateItemType(item);

        CustomGiftBoxCalculateResponse calculation =

                calculateAndValidate(

                    request.items(),

                    item.getQuantity()
                );

        // DELETE OLD COMPONENTS

        componentRepository.deleteByCartItemId(

                item.getId()
        );

        componentRepository.flush();

        // SAVE NEW COMPONENTS

        saveComponents(item, calculation.items());

        item.setUpdatedAt(java.time.Instant.now());

        cartItemRepository.saveAndFlush(item);

        cartAccessService.touchCart(cart);
    }

    // ==========================================
    // UPDATE QUANTITY
    // ==========================================

    @Transactional(propagation = Propagation.MANDATORY)
    public void updateQuantity(

            Cart cart,

            CartItem item,

            int quantity) {

        validateItemType(item);

        validateQuantity(quantity);

        if (quantity > item.getQuantity()) {

            List<CustomGiftBoxItemRequest> items =

                    getComponentRequests(item);

            calculateAndValidate(items, quantity);
        }

        item.setQuantity(quantity);

        cartItemRepository.saveAndFlush(item);

        cartAccessService.touchCart(cart);
    }

    // ==========================================
    // CALCULATE AND VALIDATE
    // ==========================================

    private CustomGiftBoxCalculateResponse
            calculateAndValidate(

                List<CustomGiftBoxItemRequest> items,

                int boxQuantity) {

        CustomGiftBoxCalculateRequest request =

                new CustomGiftBoxCalculateRequest(items);

        CustomGiftBoxCalculateResponse calculation =

                pricingService.calculate(request);

        if (!calculation.minimumQuantityReached()) {

            throw new ApiException(

                HttpStatus.BAD_REQUEST,

                "CUSTOM_GIFT_BOX_MINIMUM_NOT_REACHED",

                "Özel hediye kutusu için minimum ürün "

                    + "adedi karşılanmadı."
            );
        }

        if (!calculation.purchasable()) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "CUSTOM_GIFT_BOX_NOT_PURCHASABLE",

                "Özel hediye kutusu satın alınabilir durumda değil."
            );
        }

        // CHECK STOCK FOR ALL REQUESTED BOXES

        for (CustomGiftBoxItemResponse item
                : calculation.items()) {

            long requiredQuantity =

                    (long) item.quantity() * boxQuantity;

            if (requiredQuantity > item.stockQuantity()) {

                throw new ApiException(

                    HttpStatus.CONFLICT,

                    "INSUFFICIENT_STOCK",

                    item.productName()

                        + " ürünü için yeterli stok bulunmuyor. "

                        + "Gereken: "

                        + requiredQuantity

                        + ", Mevcut: "

                        + item.stockQuantity()
                );
            }
        }

        return calculation;
    }

    // ==========================================
    // SAVE COMPONENTS
    // ==========================================

    private void saveComponents(

            CartItem cartItem,

            List<CustomGiftBoxItemResponse> items) {

        List<CartItemComponent> components =

                new ArrayList<>();

        for (CustomGiftBoxItemResponse item : items) {

            CartItemComponent component =

                    new CartItemComponent();

            component.setCartItem(cartItem);

            component.setProduct(

                productRepository.getReferenceById(

                    item.productId()
                )
            );

            if (item.variantId() != null) {

                component.setVariant(

                    variantRepository.getReferenceById(

                        item.variantId()
                    )
                );
            }

            component.setQuantity(item.quantity());

            components.add(component);
        }

        componentRepository.saveAllAndFlush(components);
    }

    // ==========================================
    // GET COMPONENT REQUESTS
    // ==========================================

    @Transactional(propagation = Propagation.MANDATORY)
    public List<CustomGiftBoxItemRequest>
            getComponentRequests(CartItem item) {

        validateItemType(item);

        return componentRepository

                .findByCartItemIdOrderByIdAsc(

                    item.getId()
                )

                .stream()

                .map(component ->

                    new CustomGiftBoxItemRequest(

                        component.getProduct().getId(),

                        component.getVariant() != null

                            ? component.getVariant().getId()

                            : null,

                        component.getQuantity()
                    )
                )

                .toList();
    }

    // ==========================================
    // VALIDATE ITEM TYPE
    // ==========================================

    private void validateItemType(CartItem item) {

        if (item.getItemType()
                != CartItemType.CUSTOM_GIFT_BOX) {

            throw new ApiException(

                HttpStatus.BAD_REQUEST,

                "INVALID_CART_ITEM_TYPE",

                "Bu sepet kalemi özel hediye kutusu değil."
            );
        }
    }

    // ==========================================
    // VALIDATE QUANTITY
    // ==========================================

    private void validateQuantity(long quantity) {

        if (quantity < 1 || quantity > 100) {

            throw new ApiException(

                HttpStatus.BAD_REQUEST,

                "INVALID_CART_QUANTITY",

                "Kutu adedi 1 ile 100 arasında olmalıdır."
            );
        }
    }
}