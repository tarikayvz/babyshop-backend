package babyshop.mapper;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

import babyshop.dto.cart.CartIssueResponse;
import babyshop.dto.cart.CartItemComponentResponse;
import babyshop.dto.cart.CartItemResponse;

import babyshop.dto.customgiftbox.CustomGiftBoxCalculateRequest;
import babyshop.dto.customgiftbox.CustomGiftBoxCalculateResponse;
import babyshop.dto.customgiftbox.CustomGiftBoxItemRequest;

import babyshop.dto.variant.VariantSelectedOptionResponse;

import babyshop.entity.CartItem;
import babyshop.entity.CartItemComponent;
import babyshop.entity.Product;
import babyshop.entity.ProductVariant;
import babyshop.entity.GiftBox;
import babyshop.entity.GiftBoxItem;

import babyshop.enums.GiftBoxStatus;

import babyshop.exception.ApiException;

import babyshop.repository.ProductImageRepository;
import babyshop.repository.GiftBoxImageRepository;
import babyshop.repository.GiftBoxItemRepository;
import babyshop.repository.CartItemComponentRepository;

import babyshop.service.CartProductValidationService;
import babyshop.service.GiftBoxCalculationService;
import babyshop.service.CustomGiftBoxPricingService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class CartItemMapper {

    private static final BigDecimal ZERO =
            new BigDecimal("0.00");

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final ProductImageRepository
            productImageRepository;

    private final GiftBoxImageRepository
            giftBoxImageRepository;

    private final GiftBoxItemRepository
            giftBoxItemRepository;

    private final CartItemComponentRepository
            componentRepository;

    private final ProductVariantMapper variantMapper;

    private final CartProductValidationService
            productValidationService;

    private final GiftBoxCalculationService
            giftBoxCalculationService;

    private final CustomGiftBoxPricingService
            customGiftBoxPricingService;

    // ==========================================
    // MAP CART ITEM
    // ==========================================

    public CartItemResponse toResponse(CartItem item) {

        return switch (item.getItemType()) {

            case PRODUCT -> mapProduct(item);

            case GIFT_BOX -> mapGiftBox(item);

            case CUSTOM_GIFT_BOX ->
                    mapCustomGiftBox(item);
        };
    }

    // ==========================================
    // NORMAL PRODUCT
    // ==========================================

    private CartItemResponse mapProduct(CartItem item) {

        Product product = item.getProduct();

        ProductVariant variant = item.getVariant();

        List<CartIssueResponse> issues =
                new ArrayList<>();

        BigDecimal originalPrice =
                getOriginalPrice(product, variant);

        BigDecimal unitPrice =
                getEffectivePrice(product, variant);

        BigDecimal quantity =
                BigDecimal.valueOf(item.getQuantity());

        validateProductAvailability(

                item,

                product,

                variant,

                item.getQuantity(),

                issues
        );

        return new CartItemResponse(

            item.getId(),

            item.getItemType(),

            product.getId(),

            getVariantId(variant),

            null,

            product.getName(),

            product.getSlug(),

            getSku(product, variant),

            getProductImage(product.getId()),

            item.getQuantity(),

            originalPrice,

            unitPrice,

            originalPrice.subtract(unitPrice)
                .multiply(quantity),

            ZERO,

            unitPrice.multiply(quantity),

            product.getPreparationDays(),

            issues.isEmpty(),

            getSelectedOptions(variant),

            List.of(),

            List.copyOf(issues),

            item.getCreatedAt(),

            item.getUpdatedAt()
        );
    }

    // ==========================================
    // READY GIFT BOX
    // ==========================================

    private CartItemResponse mapGiftBox(CartItem item) {

        GiftBox giftBox = item.getGiftBox();

        List<GiftBoxItem> boxItems =
                giftBoxItemRepository

                    .findByGiftBoxIdOrderBySortOrderAscIdAsc(

                        giftBox.getId()
                    );

        var calculation =
                giftBoxCalculationService.calculate(

                    giftBox,

                    boxItems
                );

        List<CartIssueResponse> issues =
                new ArrayList<>();

        List<CartItemComponentResponse> components =
                new ArrayList<>();

        if (giftBox.getStatus() != GiftBoxStatus.ACTIVE) {

            issues.add(createIssue(

                item,

                "GIFT_BOX_NOT_AVAILABLE",

                "Hediye kutusu satışa açık değil."
            ));
        }

        if (!calculation.allItemsEligible()) {

            issues.add(createIssue(

                item,

                "GIFT_BOX_ITEMS_NOT_AVAILABLE",

                "Hediye kutusunun içeriği satışa uygun değil."
            ));
        }

        if (item.getQuantity()
                > calculation.availableStock()) {

            issues.add(createIssue(

                item,

                "INSUFFICIENT_GIFT_BOX_STOCK",

                "Hediye kutusu için yeterli stok bulunmuyor."
            ));
        }

        for (GiftBoxItem boxItem : boxItems) {

            Product product = boxItem.getProduct();

            ProductVariant variant = boxItem.getVariant();

            long requiredQuantity =
                    (long) boxItem.getQuantity()
                    * item.getQuantity();

            boolean available =
                    giftBoxCalculationService
                        .isItemEligible(boxItem)

                    && requiredQuantity <=
                        getStock(product, variant);

            components.add(

                mapComponent(

                    product,

                    variant,

                    boxItem.getQuantity(),

                    available
                )
            );
        }

        BigDecimal originalPrice = giftBox.getPrice();

        BigDecimal unitPrice =
                calculation.effectivePrice();

        BigDecimal quantity =
                BigDecimal.valueOf(item.getQuantity());

        return new CartItemResponse(

            item.getId(),

            item.getItemType(),

            null,

            null,

            giftBox.getId(),

            giftBox.getName(),

            giftBox.getSlug(),

            giftBox.getSku(),

            getGiftBoxImage(giftBox.getId()),

            item.getQuantity(),

            originalPrice,

            unitPrice,

            originalPrice.subtract(unitPrice)
                .multiply(quantity),

            ZERO,

            unitPrice.multiply(quantity),

            calculation.effectivePreparationDays(),

            issues.isEmpty(),

            List.of(),

            List.copyOf(components),

            List.copyOf(issues),

            item.getCreatedAt(),

            item.getUpdatedAt()
        );
    }

    // ==========================================
    // CUSTOM GIFT BOX
    // ==========================================

    private CartItemResponse mapCustomGiftBox(

            CartItem item) {

        List<CartItemComponent> savedComponents =
                componentRepository

                    .findByCartItemIdOrderByIdAsc(

                        item.getId()
                    );

        List<CartIssueResponse> issues =
                new ArrayList<>();

        List<CartItemComponentResponse> components =
                new ArrayList<>();

        List<CustomGiftBoxItemRequest> requests =
                new ArrayList<>();

        for (CartItemComponent component
                : savedComponents) {

            Product product = component.getProduct();

            ProductVariant variant =
                    component.getVariant();

            long requiredQuantity =
                    (long) component.getQuantity()
                    * item.getQuantity();

            boolean available =
                    validateProductAvailability(

                        item,

                        product,

                        variant,

                        requiredQuantity,

                        issues
                    );

            components.add(

                mapComponent(

                    product,

                    variant,

                    component.getQuantity(),

                    available
                )
            );

            requests.add(

                new CustomGiftBoxItemRequest(

                    product.getId(),

                    getVariantId(variant),

                    component.getQuantity()
                )
            );
        }

        CustomGiftBoxCalculateResponse calculation = null;

        try {

            calculation =
                    customGiftBoxPricingService.calculate(

                        new CustomGiftBoxCalculateRequest(
                            requests
                        )
                    );

            if (!calculation.purchasable()) {

                issues.add(createIssue(

                    item,

                    "CUSTOM_GIFT_BOX_NOT_PURCHASABLE",

                    "Özel kutu satın alınabilir durumda değil."
                ));
            }

        } catch (ApiException exception) {

            issues.add(createIssue(

                item,

                exception.getCode(),

                exception.getMessage()
            ));
        }

        // PRICE COULD NOT BE CALCULATED

        if (calculation == null) {

            return unavailableCustomGiftBox(

                item,

                components,

                issues
            );
        }

        BigDecimal quantity =
                BigDecimal.valueOf(item.getQuantity());

        return new CartItemResponse(

            item.getId(),

            item.getItemType(),

            null,

            null,

            null,

            "Özel Hediye Kutusu",

            null,

            null,

            null,

            item.getQuantity(),

            calculation.originalSubtotal(),

            calculation.totalPrice(),

            calculation.totalSavingsAmount()
                .multiply(quantity),

            calculation.packagingFee()
                .multiply(quantity),

            calculation.totalPrice()
                .multiply(quantity),

            calculation.preparationDays(),

            issues.isEmpty(),

            List.of(),

            List.copyOf(components),

            List.copyOf(issues),

            item.getCreatedAt(),

            item.getUpdatedAt()
        );
    }

    // ==========================================
    // UNAVAILABLE CUSTOM GIFT BOX
    // ==========================================

    private CartItemResponse unavailableCustomGiftBox(

            CartItem item,

            List<CartItemComponentResponse> components,

            List<CartIssueResponse> issues) {

        return new CartItemResponse(

            item.getId(),

            item.getItemType(),

            null,

            null,

            null,

            "Özel Hediye Kutusu",

            null,

            null,

            null,

            item.getQuantity(),

            null,

            null,

            null,

            null,

            null,

            0,

            false,

            List.of(),

            List.copyOf(components),

            List.copyOf(issues),

            item.getCreatedAt(),

            item.getUpdatedAt()
        );
    }

    // ==========================================
    // MAP COMPONENT
    // ==========================================

    private CartItemComponentResponse mapComponent(

            Product product,

            ProductVariant variant,

            int quantity,

            boolean available) {

        BigDecimal unitPrice =
                getEffectivePrice(product, variant);

        return new CartItemComponentResponse(

            product.getId(),

            getVariantId(variant),

            product.getName(),

            product.getSlug(),

            getSku(product, variant),

            getProductImage(product.getId()),

            quantity,

            unitPrice,

            unitPrice.multiply(

                BigDecimal.valueOf(quantity)
            ),

            getStock(product, variant),

            available,

            getSelectedOptions(variant)
        );
    }

    // ==========================================
    // VALIDATE PRODUCT AVAILABILITY
    // ==========================================

    private boolean validateProductAvailability(

            CartItem item,

            Product product,

            ProductVariant variant,

            long requiredQuantity,

            List<CartIssueResponse> issues) {

        try {

            productValidationService
                .validateProduct(product);

            if (product.isHasVariants()
                    && variant == null) {

                throw new ApiException(

                    org.springframework.http.HttpStatus.CONFLICT,

                    "VARIANT_REQUIRED",

                    "Ürün varyantı seçilmelidir."
                );
            }

            if (variant != null) {

                if (!product.isHasVariants()

                        || !variant.isActive()

                        || !variant.getProduct().getId()
                            .equals(product.getId())) {

                    throw new ApiException(

                        org.springframework.http.HttpStatus.CONFLICT,

                        "VARIANT_NOT_AVAILABLE",

                        "Ürün varyantı satışa uygun değil."
                    );
                }
            }

        } catch (ApiException exception) {

            issues.add(

                new CartIssueResponse(

                    exception.getCode(),

                    exception.getMessage(),

                    item.getId(),

                    product.getId(),

                    getVariantId(variant),

                    null,

                    null
                )
            );

            return false;
        }

        int availableStock =
                getStock(product, variant);

        if (requiredQuantity > availableStock) {

            issues.add(

                new CartIssueResponse(

                    "INSUFFICIENT_STOCK",

                    product.getName()
                        + " için yeterli stok bulunmuyor.",

                    item.getId(),

                    product.getId(),

                    getVariantId(variant),

                    requiredQuantity,

                    (long) availableStock
                )
            );

            return false;
        }

        return true;
    }

    // ==========================================
    // CREATE ISSUE
    // ==========================================

    private CartIssueResponse createIssue(

            CartItem item,

            String code,

            String message) {

        return new CartIssueResponse(

            code,

            message,

            item.getId(),

            null,

            null,

            null,

            null
        );
    }

    // ==========================================
    // HELPER METHODS
    // ==========================================

    private BigDecimal getOriginalPrice(

            Product product,

            ProductVariant variant) {

        return variant != null

                ? variant.getPrice()

                : product.getPrice();
    }

    private BigDecimal getEffectivePrice(

            Product product,

            ProductVariant variant) {

        return variant != null

                ? variant.getEffectivePrice()

                : product.getEffectivePrice();
    }

    private int getStock(

            Product product,

            ProductVariant variant) {

        return variant != null

                ? variant.getStockQuantity()

                : product.getStockQuantity();
    }

    private Long getVariantId(ProductVariant variant) {

        return variant != null

                ? variant.getId()

                : null;
    }

    private String getSku(

            Product product,

            ProductVariant variant) {

        return variant != null

                ? variant.getSku()

                : product.getSku();
    }

    private String getProductImage(Long productId) {

        return productImageRepository

                .findByProductIdAndPrimaryImageTrue(

                    productId
                )

                .map(image -> image.getImageUrl())

                .orElse(null);
    }

    private String getGiftBoxImage(Long giftBoxId) {

        return giftBoxImageRepository

                .findByGiftBoxIdAndPrimaryImageTrue(

                    giftBoxId
                )

                .map(image -> image.getImageUrl())

                .orElse(null);
    }

    private List<VariantSelectedOptionResponse>
            getSelectedOptions(ProductVariant variant) {

        if (variant == null) {

            return List.of();
        }

        return variantMapper

                .toResponse(variant)

                .selectedOptions();
    }
}