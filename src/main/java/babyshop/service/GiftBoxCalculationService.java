package babyshop.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import org.springframework.stereotype.Service;

import babyshop.dto.giftbox.GiftBoxCalculation;

import babyshop.entity.Category;
import babyshop.entity.GiftBox;
import babyshop.entity.GiftBoxItem;
import babyshop.entity.Product;
import babyshop.entity.ProductVariant;

import babyshop.enums.GiftBoxStatus;
import babyshop.enums.ProductStatus;

@Service
public class GiftBoxCalculationService {

    // ==========================================
    // CALCULATE GIFT BOX
    // ==========================================

    public GiftBoxCalculation calculate(

            GiftBox giftBox,

            List<GiftBoxItem> items) {

        BigDecimal itemsTotalPrice = BigDecimal.ZERO;

        BigDecimal effectivePrice =
                giftBox.getEffectivePrice();

        int availableStock = items.isEmpty()

                ? 0

                : Integer.MAX_VALUE;

        boolean allItemsEligible = !items.isEmpty();

        int effectivePreparationDays =
                giftBox.getPreparationDays();

        for (GiftBoxItem item : items) {

            BigDecimal unitPrice =
                    getUnitPrice(item);

            BigDecimal itemTotalPrice =
                    unitPrice.multiply(

                        BigDecimal.valueOf(
                            item.getQuantity()
                        )
                    );

            itemsTotalPrice =
                    itemsTotalPrice.add(itemTotalPrice);

            // Hazırlık süresi

            effectivePreparationDays = Math.max(

                    effectivePreparationDays,

                    item.getProduct().getPreparationDays()
            );

            // Ürün uygunluğu

            if (!isItemEligible(item)) {

                allItemsEligible = false;

                availableStock = 0;

                continue;
            }

            // Ürünün sağlayabileceği kutu miktarı

            int itemStock = getStockQuantity(item);

            int possibleBoxes =

                    itemStock / item.getQuantity();

            availableStock = Math.min(

                    availableStock,

                    possibleBoxes
            );
        }

        // ==========================================
        // SAVINGS
        // ==========================================

        BigDecimal savingsAmount =
                itemsTotalPrice.subtract(effectivePrice);

        if (savingsAmount.signum() < 0) {

            savingsAmount = BigDecimal.ZERO;
        }

        int savingsPercentage = calculatePercentage(

                itemsTotalPrice,

                savingsAmount
        );

        // ==========================================
        // GIFT BOX DISCOUNT
        // ==========================================

        BigDecimal discountAmount =
                giftBox.getPrice().subtract(effectivePrice);

        int discountPercentage = calculatePercentage(

                giftBox.getPrice(),

                discountAmount
        );

        // ==========================================
        // AVAILABILITY
        // ==========================================

        boolean inStock = availableStock > 0

                && allItemsEligible;

        boolean purchasable =

                giftBox.getStatus() == GiftBoxStatus.ACTIVE

                && inStock;

        return new GiftBoxCalculation(

                itemsTotalPrice.setScale(
                    2, RoundingMode.HALF_UP
                ),

                effectivePrice,

                savingsAmount.setScale(
                    2, RoundingMode.HALF_UP
                ),

                savingsPercentage,

                discountPercentage,

                availableStock,

                allItemsEligible,

                inStock,

                purchasable,

                effectivePreparationDays
        );
    }

    // ==========================================
    // UNIT PRICE
    // ==========================================

    public BigDecimal getUnitPrice(GiftBoxItem item) {

        ProductVariant variant = item.getVariant();

        return variant != null

                ? variant.getEffectivePrice()

                : item.getProduct().getEffectivePrice();
    }

    // ==========================================
    // STOCK QUANTITY
    // ==========================================

    public int getStockQuantity(GiftBoxItem item) {

        ProductVariant variant = item.getVariant();

        return variant != null

                ? variant.getStockQuantity()

                : item.getProduct().getStockQuantity();
    }

    // ==========================================
    // ITEM ELIGIBILITY
    // ==========================================

    public boolean isItemEligible(GiftBoxItem item) {

        Product product = item.getProduct();

        ProductVariant variant = item.getVariant();

        if (product.getStatus() != ProductStatus.ACTIVE

                || !product.isGiftBoxEligible()

                || !isCategoryActive(product.getCategory())) {

            return false;
        }

        if (product.isHasVariants()) {

            return variant != null

                    && variant.isActive()

                    && variant.getProduct().getId()
                        .equals(product.getId());
        }

        return variant == null;
    }

    // ==========================================
    // CATEGORY ELIGIBILITY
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
    // PERCENTAGE CALCULATION
    // ==========================================

    private int calculatePercentage(

            BigDecimal basePrice,

            BigDecimal amount) {

        if (basePrice.signum() <= 0

                || amount.signum() <= 0) {

            return 0;
        }

        return amount

                .multiply(BigDecimal.valueOf(100))

                .divide(

                    basePrice,

                    0,

                    RoundingMode.DOWN
                )

                .intValue();
    }
}