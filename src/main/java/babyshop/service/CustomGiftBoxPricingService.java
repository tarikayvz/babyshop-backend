package babyshop.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.customgiftbox.*;
import babyshop.dto.variant.VariantSelectedOptionResponse;

import babyshop.entity.Category;
import babyshop.entity.Product;
import babyshop.entity.ProductVariant;
import babyshop.entity.CustomGiftBoxSettings;
import babyshop.entity.CustomGiftBoxDiscountTier;

import babyshop.enums.ProductStatus;

import babyshop.exception.ApiException;

import babyshop.mapper.ProductVariantMapper;

import babyshop.repository.CustomGiftBoxSettingsRepository;
import babyshop.repository.CustomGiftBoxDiscountTierRepository;
import babyshop.repository.ProductRepository;
import babyshop.repository.ProductVariantRepository;
import babyshop.repository.ProductImageRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CustomGiftBoxPricingService {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final Long SETTINGS_ID = 1L;

    private static final BigDecimal ONE_HUNDRED =
            BigDecimal.valueOf(100);

    private static final BigDecimal ZERO_MONEY =
            BigDecimal.ZERO.setScale(2);

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final CustomGiftBoxSettingsRepository
            settingsRepository;

    private final CustomGiftBoxDiscountTierRepository
            tierRepository;

    private final ProductRepository
            productRepository;

    private final ProductVariantRepository
            variantRepository;

    private final ProductImageRepository
            imageRepository;

    private final ProductVariantMapper
            variantMapper;

    // ==========================================
    // ITEM KEY
    // ==========================================

    private record ItemKey(

            Long productId,

            Long variantId

    ) {}

    // ==========================================
    // CALCULATE CUSTOM GIFT BOX
    // ==========================================

    @Transactional(
    	    readOnly = true,
    	    isolation = Isolation.REPEATABLE_READ,
    	    noRollbackFor = ApiException.class
    	)
    public CustomGiftBoxCalculateResponse calculate(

            CustomGiftBoxCalculateRequest request) {

        CustomGiftBoxSettings settings =
                findSettings();

        if (!settings.isEnabled()) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "CUSTOM_GIFT_BOX_DISABLED",

                "Kendi hediye kutunu oluştur sistemi şu anda kapalı."
            );
        }

        // ======================================
        // NORMALIZE ITEMS
        // ======================================

        Map<ItemKey, Integer> normalizedItems =
                normalizeItems(request.items());

        int totalQuantity = normalizedItems

                .values()

                .stream()

                .mapToInt(Integer::intValue)

                .sum();

        if (totalQuantity > settings.getMaxItems()) {

            throw badRequest(

                "MAX_ITEM_QUANTITY_EXCEEDED",

                "Bir kutuya en fazla "

                + settings.getMaxItems()

                + " ürün eklenebilir."
            );
        }

        // ======================================
        // INITIAL VALUES
        // ======================================

        List<CustomGiftBoxItemResponse> items =
                new ArrayList<>();

        BigDecimal originalSubtotal = ZERO_MONEY;

        BigDecimal subtotal = ZERO_MONEY;

        int preparationDays =
                settings.getPreparationDays();

        // ======================================
        // CALCULATE ITEMS
        // ======================================

        for (Map.Entry<ItemKey, Integer> entry
                : normalizedItems.entrySet()) {

            ItemKey key = entry.getKey();

            int quantity = entry.getValue();

            CustomGiftBoxItemResponse item =

                    calculateItem(

                        key,

                        quantity,

                        settings
                    );

            items.add(item);

            originalSubtotal = originalSubtotal.add(

                item.originalUnitPrice().multiply(

                    BigDecimal.valueOf(quantity)
                )
            );

            subtotal = subtotal.add(

                item.totalPrice()
            );

            preparationDays = Math.max(

                preparationDays,

                item.preparationDays()
            );
        }

        // ======================================
        // MINIMUM QUANTITY
        // ======================================

        boolean minimumQuantityReached =

                totalQuantity >= settings.getMinItems();

        // ======================================
        // DISCOUNT TIERS
        // ======================================

        List<CustomGiftBoxDiscountTier> activeTiers =

                tierRepository
                    .findBySettingsIdAndActiveTrueOrderByMinQuantityAsc(
                        SETTINGS_ID
                    );

        CustomGiftBoxDiscountTier appliedTier = null;

        CustomGiftBoxDiscountTier nextTier = null;

        for (CustomGiftBoxDiscountTier tier
                : activeTiers) {

            if (tier.getMinQuantity() < settings.getMinItems()

                    || tier.getMinQuantity() > settings.getMaxItems()) {

                continue;
            }

            if (tier.getMinQuantity() <= totalQuantity) {

                if (minimumQuantityReached) {

                    appliedTier = tier;
                }

            } else {

                nextTier = tier;

                break;
            }
        }

        // ======================================
        // DISCOUNT PERCENTAGE
        // ======================================

        BigDecimal discountPercentage =

                appliedTier == null

                    ? ZERO_MONEY

                    : appliedTier.getDiscountPercentage();

        // ======================================
        // DISCOUNT AMOUNT
        // ======================================

        BigDecimal discountAmount = subtotal

                .multiply(discountPercentage)

                .divide(

                    ONE_HUNDRED,

                    2,

                    RoundingMode.HALF_UP
                );

        // ======================================
        // PRODUCT SAVINGS
        // ======================================

        BigDecimal productSavingsAmount =

                originalSubtotal.subtract(subtotal);

        BigDecimal totalSavingsAmount =

                productSavingsAmount.add(discountAmount);

        // ======================================
        // PACKAGING FEE
        // ======================================

        BigDecimal packagingFee =
                settings.getPackagingFee();

        // ======================================
        // FINAL PRICE
        // ======================================

        BigDecimal totalPrice = subtotal

                .subtract(discountAmount)

                .add(packagingFee)

                .setScale(

                    2,

                    RoundingMode.HALF_UP
                );

        // ======================================
        // NEXT DISCOUNT TIER
        // ======================================

        CustomGiftBoxNextTierResponse nextTierResponse =

                nextTier == null

                    ? null

                    : new CustomGiftBoxNextTierResponse(

                        nextTier.getId(),

                        nextTier.getName(),

                        nextTier.getMinQuantity(),

                        nextTier.getMinQuantity()
                            - totalQuantity,

                        nextTier.getDiscountPercentage()
                    );

        // ======================================
        // RESPONSE
        // ======================================

        return new CustomGiftBoxCalculateResponse(

                List.copyOf(items),

                items.size(),

                totalQuantity,

                settings.getMinItems(),

                settings.getMaxItems(),

                minimumQuantityReached,

                minimumQuantityReached,

                originalSubtotal,

                subtotal,

                productSavingsAmount,

                appliedTier == null
                    ? null
                    : appliedTier.getId(),

                appliedTier == null
                    ? null
                    : appliedTier.getName(),

                discountPercentage,

                discountAmount,

                packagingFee,

                totalSavingsAmount,

                totalPrice,

                preparationDays,

                nextTierResponse
        );
    }

    // ==========================================
    // CALCULATE SINGLE ITEM
    // ==========================================

    private CustomGiftBoxItemResponse calculateItem(

            ItemKey key,

            int quantity,

            CustomGiftBoxSettings settings) {

        Product product = productRepository

                .findById(key.productId())

                .orElseThrow(() -> new ApiException(

                    HttpStatus.NOT_FOUND,

                    "PRODUCT_NOT_FOUND",

                    "Ürün bulunamadı."
                ));

        validateProduct(product);

        ProductVariant variant =

                resolveVariant(

                    product,

                    key.variantId()
                );

        // ======================================
        // PRICE
        // ======================================

        BigDecimal originalUnitPrice =

                variant == null

                    ? product.getPrice()

                    : variant.getPrice();

        BigDecimal unitPrice =

                variant == null

                    ? product.getEffectivePrice()

                    : variant.getEffectivePrice();

        boolean discounted =

                unitPrice.compareTo(originalUnitPrice) < 0;

        if (discounted

                && !settings.isAllowDiscountedProducts()) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "DISCOUNTED_PRODUCT_NOT_ALLOWED",

                product.getName()

                + " indirimli olduğu için kutuya eklenemez."
            );
        }

        // ======================================
        // STOCK
        // ======================================

        int stockQuantity =

                variant == null

                    ? product.getStockQuantity()

                    : variant.getStockQuantity();

        if (quantity > stockQuantity) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "INSUFFICIENT_STOCK",

                product.getName()

                + " için yeterli stok bulunmuyor."
            );
        }

        // ======================================
        // TOTAL PRICE
        // ======================================

        BigDecimal totalPrice = unitPrice.multiply(

                BigDecimal.valueOf(quantity)
        );

        // ======================================
        // IMAGE
        // ======================================

        String imageUrl = imageRepository

                .findByProductIdAndPrimaryImageTrue(

                    product.getId()
                )

                .map(image -> image.getImageUrl())

                .orElse(null);

        // ======================================
        // VARIANT OPTIONS
        // ======================================

        List<VariantSelectedOptionResponse> selectedOptions =

                variant == null

                    ? List.of()

                    : variantMapper

                        .toResponse(variant)

                        .selectedOptions();

        // ======================================
        // RESPONSE
        // ======================================

        return new CustomGiftBoxItemResponse(

                product.getId(),

                variant == null
                    ? null
                    : variant.getId(),

                product.getName(),

                product.getSlug(),

                variant == null
                    ? product.getSku()
                    : variant.getSku(),

                imageUrl,

                quantity,

                originalUnitPrice,

                unitPrice,

                totalPrice,

                stockQuantity,

                discounted,

                product.getPreparationDays(),

                selectedOptions
        );
    }

    // ==========================================
    // NORMALIZE DUPLICATE ITEMS
    // ==========================================

    private Map<ItemKey, Integer> normalizeItems(

            List<CustomGiftBoxItemRequest> items) {

        if (items == null

                || items.isEmpty()

                || items.size() > 100) {

            throw badRequest(

                "INVALID_GIFT_BOX_ITEMS",

                "Geçerli ürünler seçilmelidir."
            );
        }

        Map<ItemKey, Integer> normalizedItems =
                new LinkedHashMap<>();

        for (CustomGiftBoxItemRequest item : items) {

            if (item == null

                    || item.productId() == null

                    || item.productId() <= 0

                    || (item.variantId() != null
                        && item.variantId() <= 0)

                    || item.quantity() == null

                    || item.quantity() < 1

                    || item.quantity() > 100) {

                throw badRequest(

                    "INVALID_ITEM_QUANTITY",

                    "Geçersiz ürün veya adet bilgisi."
                );
            }

            ItemKey key = new ItemKey(

                    item.productId(),

                    item.variantId()
            );

            int quantity = normalizedItems

                    .getOrDefault(key, 0)

                    + item.quantity();

            if (quantity > 100) {

                throw badRequest(

                    "INVALID_ITEM_QUANTITY",

                    "Bir ürün için maksimum adet aşıldı."
                );
            }

            normalizedItems.put(

                key,

                quantity
            );
        }

        return normalizedItems;
    }

    // ==========================================
    // VALIDATE PRODUCT
    // ==========================================

    private void validateProduct(Product product) {

        if (product.getStatus()
                != ProductStatus.ACTIVE) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "PRODUCT_NOT_ACTIVE",

                "Ürün şu anda satışa açık değil."
            );
        }

        if (!product.isGiftBoxEligible()) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "PRODUCT_NOT_GIFT_BOX_ELIGIBLE",

                product.getName()

                + " hediye kutusuna eklenemez."
            );
        }

        if (!isCategoryActive(product.getCategory())) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "CATEGORY_INACTIVE",

                "Ürünün kategorisi aktif değil."
            );
        }
    }

    // ==========================================
    // RESOLVE VARIANT
    // ==========================================

    private ProductVariant resolveVariant(

            Product product,

            Long variantId) {

        if (!product.isHasVariants()) {

            if (variantId != null) {

                throw badRequest(

                    "VARIANT_NOT_ALLOWED",

                    "Bu ürünün varyantı bulunmuyor."
                );
            }

            return null;
        }

        if (variantId == null) {

            throw badRequest(

                "VARIANT_REQUIRED",

                "Bu ürün için varyant seçilmelidir."
            );
        }

        ProductVariant variant = variantRepository

                .findByIdAndProductId(

                    variantId,

                    product.getId()
                )

                .orElseThrow(() -> new ApiException(

                    HttpStatus.NOT_FOUND,

                    "VARIANT_NOT_FOUND",

                    "Ürün varyantı bulunamadı."
                ));

        if (!variant.isActive()) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "VARIANT_NOT_ACTIVE",

                "Seçilen varyant satışa açık değil."
            );
        }

        return variant;
    }

    // ==========================================
    // CATEGORY VALIDATION
    // ==========================================

    private boolean isCategoryActive(Category category) {

        Category current = category;

        while (current != null) {

            if (!current.isActive()) {

                return false;
            }

            current = current.getParent();
        }

        return true;
    }

    // ==========================================
    // FIND SETTINGS
    // ==========================================

    private CustomGiftBoxSettings findSettings() {

        return settingsRepository

                .findById(SETTINGS_ID)

                .orElseThrow(() -> new ApiException(

                    HttpStatus.INTERNAL_SERVER_ERROR,

                    "CUSTOM_GIFT_BOX_SETTINGS_NOT_FOUND",

                    "Hediye kutusu ayarları bulunamadı."
                ));
    }

    // ==========================================
    // EXCEPTIONS
    // ==========================================

    private ApiException badRequest(

            String code,

            String message) {

        return new ApiException(

                HttpStatus.BAD_REQUEST,

                code,

                message
        );
    }
}