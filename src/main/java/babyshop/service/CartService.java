package babyshop.service;

import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.cart.AddProductToCartRequest;
import babyshop.dto.cart.AddGiftBoxToCartRequest;
import babyshop.dto.cart.AddCustomGiftBoxToCartRequest;
import babyshop.dto.cart.UpdateCartItemQuantityRequest;
import babyshop.dto.cart.UpdateCustomGiftBoxRequest;

import babyshop.entity.Cart;
import babyshop.entity.CartItem;
import babyshop.entity.Product;
import babyshop.entity.ProductVariant;

import babyshop.enums.CartItemType;

import babyshop.exception.ApiException;

import babyshop.repository.CartItemRepository;
import babyshop.repository.CartItemComponentRepository;

import lombok.RequiredArgsConstructor;

import babyshop.dto.cart.CartResponse;

@Service
@RequiredArgsConstructor
public class CartService {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final int MAX_ITEM_QUANTITY = 100;

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final CartAccessService cartAccessService;

    private final CartItemRepository cartItemRepository;

    private final CartItemComponentRepository
            componentRepository;

    private final CartProductValidationService
            productValidationService;

    private final CartGiftBoxService giftBoxService;

    private final CartCustomGiftBoxService
            customGiftBoxService;

    private final CartStockValidationService
            stockValidationService;
    
    private final CartPricingService cartPricingService;

    // ==========================================
    // INITIALIZE CART
    // ==========================================

    @Transactional
    public Long initializeCart(Long userId) {

        Cart cart = cartAccessService

                .getOrCreateLockedCart(userId);

        return cart.getId();
    }
    
 // ==========================================
 // GET CART
 // ==========================================

 @Transactional
 public CartResponse getCart(Long userId) {

     Cart cart = cartAccessService

             .getOrCreateLockedCart(userId);

     return cartPricingService.calculate(cart);
 }

    // ==========================================
    // GET CART ITEM COUNT
    // ==========================================

    @Transactional
    public long getItemCount(Long userId) {

        Cart cart = cartAccessService

                .getOrCreateLockedCart(userId);

        return cartItemRepository

                .countByCartId(cart.getId());
    }

    // ==========================================
    // ADD PRODUCT
    // ==========================================

    @Transactional
    public Long addProduct(

            Long userId,

            AddProductToCartRequest request) {

        Cart cart = cartAccessService

                .getOrCreateLockedCart(userId);

        validateQuantity(request.quantity());

        Product product = productValidationService

                .findAvailableProduct(request.productId());

        ProductVariant variant = productValidationService

                .resolveVariant(

                    product,

                    request.variantId()
                );

        Optional<CartItem> existingItem =

                findExistingProductItem(

                    cart,

                    product,

                    variant
                );

        CartItem item;

        long newQuantity;

        if (existingItem.isPresent()) {

            item = existingItem.get();

            newQuantity = (long) item.getQuantity()

                    + request.quantity();

        } else {

            cartAccessService.validateCartCapacity(cart);

            item = new CartItem();

            item.setCart(cart);

            item.setItemType(CartItemType.PRODUCT);

            item.setProduct(product);

            item.setVariant(variant);

            newQuantity = request.quantity();
        }

        validateQuantity(newQuantity);

        productValidationService.validateStock(

                product,

                variant,

                newQuantity
        );

        item.setQuantity((int) newQuantity);

        CartItem savedItem = cartItemRepository

                .saveAndFlush(item);

        // VALIDATE ALL CART STOCK REQUIREMENTS

        stockValidationService.validateCartStock(cart);

        cartAccessService.touchCart(cart);

        return savedItem.getId();
    }

    // ==========================================
    // ADD READY GIFT BOX
    // ==========================================

    @Transactional
    public Long addGiftBox(

            Long userId,

            AddGiftBoxToCartRequest request) {

        Cart cart = cartAccessService

                .getOrCreateLockedCart(userId);

        Long cartItemId = giftBoxService.addGiftBox(

                cart,

                request
        );

        stockValidationService.validateCartStock(cart);

        return cartItemId;
    }

    // ==========================================
    // ADD CUSTOM GIFT BOX
    // ==========================================

    @Transactional
    public Long addCustomGiftBox(

            Long userId,

            AddCustomGiftBoxToCartRequest request) {

        Cart cart = cartAccessService

                .getOrCreateLockedCart(userId);

        Long cartItemId = customGiftBoxService

                .addCustomGiftBox(

                    cart,

                    request
                );

        stockValidationService.validateCartStock(cart);

        return cartItemId;
    }

    // ==========================================
    // UPDATE ITEM QUANTITY
    // ==========================================

    @Transactional
    public void updateItemQuantity(

            Long userId,

            Long cartItemId,

            UpdateCartItemQuantityRequest request) {

        Cart cart = cartAccessService

                .getOrCreateLockedCart(userId);

        CartItem item = cartAccessService

                .findCartItem(cart, cartItemId);

        validateQuantity(request.quantity());

        int previousQuantity = item.getQuantity();

        if (request.quantity() == previousQuantity) {

            return;
        }

        switch (item.getItemType()) {

            case PRODUCT -> updateProductQuantity(

                cart,

                item,

                request.quantity()
            );

            case GIFT_BOX -> giftBoxService.updateQuantity(

                cart,

                item,

                request.quantity()
            );

            case CUSTOM_GIFT_BOX ->

                customGiftBoxService.updateQuantity(

                    cart,

                    item,

                    request.quantity()
                );
        }

        // ONLY VALIDATE WHEN QUANTITY INCREASES

        if (request.quantity() > previousQuantity) {

            stockValidationService.validateCartStock(cart);
        }
    }

    // ==========================================
    // UPDATE PRODUCT QUANTITY
    // ==========================================

    private void updateProductQuantity(

            Cart cart,

            CartItem item,

            int quantity) {

        if (quantity > item.getQuantity()) {

            Product product = productValidationService

                    .findAvailableProduct(

                        item.getProduct().getId()
                    );

            Long variantId = item.getVariant() != null

                    ? item.getVariant().getId()

                    : null;

            ProductVariant variant = productValidationService

                    .resolveVariant(product, variantId);

            productValidationService.validateStock(

                    product,

                    variant,

                    quantity
            );
        }

        item.setQuantity(quantity);

        cartItemRepository.saveAndFlush(item);

        cartAccessService.touchCart(cart);
    }

    // ==========================================
    // UPDATE CUSTOM GIFT BOX CONTENT
    // ==========================================

    @Transactional
    public void updateCustomGiftBox(

            Long userId,

            Long cartItemId,

            UpdateCustomGiftBoxRequest request) {

        Cart cart = cartAccessService

                .getOrCreateLockedCart(userId);

        CartItem item = cartAccessService

                .findCartItem(cart, cartItemId);

        customGiftBoxService.updateComponents(

                cart,

                item,

                request
        );

        stockValidationService.validateCartStock(cart);
    }

    // ==========================================
    // REMOVE CART ITEM
    // ==========================================

    @Transactional
    public void removeItem(

            Long userId,

            Long cartItemId) {

        Cart cart = cartAccessService

                .getOrCreateLockedCart(userId);

        CartItem item = cartAccessService

                .findCartItem(cart, cartItemId);

        componentRepository.deleteByCartItemId(

                item.getId()
        );

        componentRepository.flush();

        cartItemRepository.delete(item);

        cartItemRepository.flush();

        cartAccessService.touchCart(cart);
    }

    // ==========================================
    // CLEAR CART
    // ==========================================

    @Transactional
    public void clearCart(Long userId) {

        Cart cart = cartAccessService
            .getOrCreateLockedCart(userId);

        List<CartItem> items = cartItemRepository
            .findByCartIdOrderByCreatedAtAscIdAsc(
                cart.getId()
            );

        cart.setCouponCode(null);

        if (!items.isEmpty()) {

            for (CartItem item : items) {

                componentRepository.deleteByCartItemId(
                    item.getId()
                );
            }

            componentRepository.flush();

            cartItemRepository.deleteAll(items);

            cartItemRepository.flush();
        }

        cartAccessService.touchCart(cart);
    }

    // ==========================================
    // FIND EXISTING PRODUCT ITEM
    // ==========================================

    private Optional<CartItem> findExistingProductItem(

            Cart cart,

            Product product,

            ProductVariant variant) {

        if (variant == null) {

            return cartItemRepository

                .findByCartIdAndItemTypeAndProductIdAndVariantIsNull(

                    cart.getId(),

                    CartItemType.PRODUCT,

                    product.getId()
                );
        }

        return cartItemRepository

            .findByCartIdAndItemTypeAndProductIdAndVariantId(

                cart.getId(),

                CartItemType.PRODUCT,

                product.getId(),

                variant.getId()
            );
    }

    // ==========================================
    // VALIDATE QUANTITY
    // ==========================================

    private void validateQuantity(long quantity) {

        if (quantity < 1 || quantity > MAX_ITEM_QUANTITY) {

            throw new ApiException(

                HttpStatus.BAD_REQUEST,

                "INVALID_CART_QUANTITY",

                "Sepet kalemi adedi 1 ile 100 arasında olmalıdır."
            );
        }
    }
}