package babyshop.service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.entity.Cart;
import babyshop.entity.CartItem;
import babyshop.entity.CartItemComponent;
import babyshop.entity.GiftBox;
import babyshop.entity.GiftBoxItem;
import babyshop.entity.Product;
import babyshop.entity.ProductVariant;
import babyshop.entity.CustomGiftBoxSettings;

import babyshop.enums.CartItemType;

import babyshop.exception.ApiException;

import babyshop.repository.CartItemRepository;
import babyshop.repository.CartItemComponentRepository;
import babyshop.repository.GiftBoxRepository;
import babyshop.repository.GiftBoxItemRepository;
import babyshop.repository.ProductRepository;
import babyshop.repository.ProductVariantRepository;
import babyshop.repository.CustomGiftBoxSettingsRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CheckoutLockService {

    private final CartItemRepository itemRepository;

    private final CartItemComponentRepository componentRepository;

    private final GiftBoxRepository giftBoxRepository;

    private final GiftBoxItemRepository giftBoxItemRepository;

    private final ProductRepository productRepository;

    private final ProductVariantRepository variantRepository;

    private final CustomGiftBoxSettingsRepository settingsRepository;

    private final EntityManager entityManager;

    // ==========================================
    // LOCK CHECKOUT RESOURCES
    // ==========================================

    @Transactional(propagation = Propagation.MANDATORY)
    public void lockResources(Cart cart) {

        List<CartItem> items =
                itemRepository
                    .findByCartIdOrderByCreatedAtAscIdAsc(
                        cart.getId()
                    );

        // Prevent category changes during checkout.

        entityManager.createNativeQuery(
            "LOCK TABLE categories IN SHARE MODE"
        ).executeUpdate();

        // ======================================
        // CUSTOM GIFT BOX SETTINGS
        // ======================================

        boolean hasCustomGiftBox = items.stream()

                .anyMatch(item ->
                    item.getItemType()
                        == CartItemType.CUSTOM_GIFT_BOX
                );

        if (hasCustomGiftBox) {

            CustomGiftBoxSettings settings =
                    settingsRepository
                        .findByIdForUpdate(1L)

                        .orElseThrow(() ->
                            unavailable(
                                "CUSTOM_GIFT_BOX_SETTINGS_NOT_FOUND"
                            )
                        );

            entityManager.refresh(

                settings,

                LockModeType.PESSIMISTIC_WRITE
            );
            
            entityManager.createNativeQuery(
            	    "LOCK TABLE promotions IN SHARE ROW EXCLUSIVE MODE"
            	).executeUpdate();
        }

        // ======================================
        // COLLECT GIFT BOX IDS
        // ======================================

        Set<Long> giftBoxIds = new TreeSet<>();

        for (CartItem item : items) {

            if (item.getItemType()
                    == CartItemType.GIFT_BOX) {

                giftBoxIds.add(
                    item.getGiftBox().getId()
                );
            }
        }

        // ======================================
        // LOCK GIFT BOXES
        // ======================================

        for (Long giftBoxId : giftBoxIds) {

            GiftBox giftBox =
                    giftBoxRepository
                        .findByIdForUpdate(giftBoxId)

                        .orElseThrow(() ->
                            unavailable("GIFT_BOX_NOT_FOUND")
                        );

            entityManager.refresh(

                giftBox,

                LockModeType.PESSIMISTIC_WRITE
            );
        }

        // ======================================
        // COLLECT PRODUCT AND VARIANT IDS
        // ======================================

        Map<Long, Set<Long>> productVariants =
                new TreeMap<>();

        for (CartItem item : items) {

            switch (item.getItemType()) {

                case PRODUCT -> addProduct(

                    productVariants,

                    item.getProduct(),

                    item.getVariant()
                );

                case GIFT_BOX -> {

                    List<GiftBoxItem> giftBoxItems =
                            giftBoxItemRepository
                                .findByGiftBoxIdOrderBySortOrderAscIdAsc(
                                    item.getGiftBox().getId()
                                );

                    for (GiftBoxItem component : giftBoxItems) {

                        addProduct(

                            productVariants,

                            component.getProduct(),

                            component.getVariant()
                        );
                    }
                }

                case CUSTOM_GIFT_BOX -> {

                    List<CartItemComponent> components =
                            componentRepository
                                .findByCartItemIdOrderByIdAsc(
                                    item.getId()
                                );

                    for (CartItemComponent component : components) {

                        addProduct(

                            productVariants,

                            component.getProduct(),

                            component.getVariant()
                        );
                    }
                }
            }
        }

        // ======================================
        // LOCK ALL PRODUCTS
        // ======================================

        for (Long productId : productVariants.keySet()) {

            Product product =
                    productRepository
                        .findByIdForUpdate(productId)

                        .orElseThrow(() ->
                            unavailable("PRODUCT_NOT_FOUND")
                        );

            entityManager.refresh(

                product,

                LockModeType.PESSIMISTIC_WRITE
            );
        }

        // ======================================
        // LOCK ALL VARIANTS
        // ======================================

        for (var entry : productVariants.entrySet()) {

            Long productId = entry.getKey();

            for (Long variantId : entry.getValue()) {

                ProductVariant variant =
                        variantRepository
                            .findByIdAndProductIdForUpdate(

                                variantId,

                                productId
                            )

                            .orElseThrow(() ->
                                unavailable("VARIANT_NOT_FOUND")
                            );

                entityManager.refresh(

                    variant,

                    LockModeType.PESSIMISTIC_WRITE
                );
            }
        }
    }

    // ==========================================
    // ADD PRODUCT REQUIREMENT
    // ==========================================

    private void addProduct(

            Map<Long, Set<Long>> productVariants,

            Product product,

            ProductVariant variant) {

        Set<Long> variantIds =
                productVariants.computeIfAbsent(

                    product.getId(),

                    id -> new TreeSet<>()
                );

        if (variant != null) {

            variantIds.add(variant.getId());
        }
    }

    private ApiException unavailable(String code) {

        return new ApiException(

            HttpStatus.CONFLICT,

            code,

            "Sepetteki urun veya kutu artik kullanilabilir degil"
        );
    }
}