package babyshop.service;

import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.cart.AddGiftBoxToCartRequest;

import babyshop.entity.Cart;
import babyshop.entity.CartItem;
import babyshop.entity.GiftBox;
import babyshop.entity.GiftBoxItem;

import babyshop.enums.CartItemType;
import babyshop.enums.GiftBoxStatus;

import babyshop.exception.ApiException;

import babyshop.repository.CartItemRepository;
import babyshop.repository.GiftBoxRepository;
import babyshop.repository.GiftBoxItemRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CartGiftBoxService {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final CartAccessService cartAccessService;

    private final CartItemRepository cartItemRepository;

    private final GiftBoxRepository giftBoxRepository;

    private final GiftBoxItemRepository giftBoxItemRepository;

    private final GiftBoxCalculationService calculationService;

    // ==========================================
    // ADD GIFT BOX
    // ==========================================

    @Transactional(propagation = Propagation.MANDATORY)
    public Long addGiftBox(

            Cart cart,

            AddGiftBoxToCartRequest request) {

        validateQuantity(request.quantity());

        GiftBox giftBox = findAvailableGiftBox(

                request.giftBoxId()
        );

        Optional<CartItem> existingItem =

                cartItemRepository
                    .findByCartIdAndItemTypeAndGiftBoxId(

                        cart.getId(),

                        CartItemType.GIFT_BOX,

                        giftBox.getId()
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

            item.setItemType(CartItemType.GIFT_BOX);

            item.setGiftBox(giftBox);

            newQuantity = request.quantity();
        }

        validateQuantity(newQuantity);

        validateAvailability(giftBox, newQuantity);

        item.setQuantity((int) newQuantity);

        CartItem savedItem = cartItemRepository

                .saveAndFlush(item);

        cartAccessService.touchCart(cart);

        return savedItem.getId();
    }

    // ==========================================
    // UPDATE QUANTITY
    // ==========================================

    @Transactional(propagation = Propagation.MANDATORY)
    public void updateQuantity(

            Cart cart,

            CartItem item,

            int quantity) {

        validateQuantity(quantity);

        if (quantity > item.getQuantity()) {

            GiftBox giftBox = findAvailableGiftBox(

                    item.getGiftBox().getId()
            );

            validateAvailability(giftBox, quantity);
        }

        item.setQuantity(quantity);

        cartItemRepository.saveAndFlush(item);

        cartAccessService.touchCart(cart);
    }

    // ==========================================
    // FIND AVAILABLE GIFT BOX
    // ==========================================

    private GiftBox findAvailableGiftBox(Long giftBoxId) {

        GiftBox giftBox = giftBoxRepository

                .findById(giftBoxId)

                .orElseThrow(() -> new ApiException(

                    HttpStatus.NOT_FOUND,

                    "GIFT_BOX_NOT_FOUND",

                    "Hediye kutusu bulunamadı."
                ));

        if (giftBox.getStatus() != GiftBoxStatus.ACTIVE) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "GIFT_BOX_NOT_AVAILABLE",

                "Hediye kutusu satışa açık değil."
            );
        }

        return giftBox;
    }

    // ==========================================
    // VALIDATE AVAILABILITY
    // ==========================================

    private void validateAvailability(

            GiftBox giftBox,

            long quantity) {

        List<GiftBoxItem> items = giftBoxItemRepository

                .findByGiftBoxIdOrderBySortOrderAscIdAsc(

                    giftBox.getId()
                );

        var calculation = calculationService.calculate(

                giftBox,

                items
        );

        if (!calculation.allItemsEligible()) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "GIFT_BOX_ITEMS_NOT_AVAILABLE",

                "Hediye kutusunun içeriği satışa uygun değil."
            );
        }

        if (quantity > calculation.availableStock()) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "INSUFFICIENT_GIFT_BOX_STOCK",

                "Hediye kutusu için yeterli stok bulunmuyor. "

                    + "Mevcut stok: "

                    + calculation.availableStock()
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