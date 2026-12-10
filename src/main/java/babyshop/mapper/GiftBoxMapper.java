package babyshop.mapper;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Component;

import babyshop.dto.giftbox.*;
import babyshop.dto.variant.VariantSelectedOptionResponse;

import babyshop.entity.GiftBox;
import babyshop.entity.GiftBoxItem;
import babyshop.entity.Product;
import babyshop.entity.ProductVariant;

import babyshop.repository.ProductImageRepository;
import babyshop.repository.GiftBoxImageRepository;

import babyshop.service.GiftBoxCalculationService;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class GiftBoxMapper {

    private final ProductImageRepository imageRepository;

    private final ProductVariantMapper variantMapper;

    private final GiftBoxCalculationService calculationService;

    private final GiftBoxImageRepository giftBoxImageRepository;

    private final GiftBoxImageMapper giftBoxImageMapper;

    // ==========================================
    // MAP ITEM
    // ==========================================

    public GiftBoxItemResponse toItemResponse(

            GiftBoxItem item) {

        Product product = item.getProduct();

        ProductVariant variant = item.getVariant();

        BigDecimal unitPrice =
                calculationService.getUnitPrice(item);

        int stockQuantity =
                calculationService.getStockQuantity(item);

        boolean available =

                calculationService.isItemEligible(item)

                && stockQuantity >= item.getQuantity();

        String imageUrl = imageRepository

                .findByProductIdAndPrimaryImageTrue(

                        product.getId()
                )

                .map(image -> image.getImageUrl())

                .orElse(null);

        List<VariantSelectedOptionResponse> selectedOptions =

                variant == null

                    ? List.of()

                    : variantMapper

                        .toResponse(variant)

                        .selectedOptions();

        return new GiftBoxItemResponse(

                item.getId(),

                product.getId(),

                product.getName(),

                product.getSlug(),

                variant == null
                    ? null
                    : variant.getId(),

                variant == null
                    ? product.getSku()
                    : variant.getSku(),

                item.getQuantity(),

                unitPrice,

                unitPrice.multiply(

                    BigDecimal.valueOf(item.getQuantity())
                ),

                stockQuantity,

                available,

                imageUrl,

                item.getSortOrder(),

                selectedOptions,

                item.getCreatedAt()
        );
    }

    // ==========================================
    // MAP GIFT BOX
    // ==========================================

    public GiftBoxResponse toResponse(

            GiftBox giftBox,

            List<GiftBoxItem> items) {

        GiftBoxCalculation calculation =

                calculationService.calculate(

                        giftBox,

                        items
                );

        List<GiftBoxItemResponse> itemResponses =

                items.stream()

                    .map(this::toItemResponse)

                    .toList();

        int totalQuantity = items.stream()

                .mapToInt(GiftBoxItem::getQuantity)

                .sum();

        // ======================================
        // GIFT BOX IMAGES
        // ======================================

        List<GiftBoxImageResponse> images =

                giftBoxImageRepository

                    .findByGiftBoxIdOrderBySortOrderAscIdAsc(
                        giftBox.getId()
                    )

                    .stream()

                    .map(giftBoxImageMapper::toResponse)

                    .toList();

        String primaryImageUrl = images.stream()

                .filter(GiftBoxImageResponse::primaryImage)

                .map(GiftBoxImageResponse::imageUrl)

                .findFirst()

                .orElse(null);

        return new GiftBoxResponse(

                giftBox.getId(),

                giftBox.getName(),

                giftBox.getSlug(),

                giftBox.getSku(),

                giftBox.getShortDescription(),

                giftBox.getDescription(),

                giftBox.getPrice(),

                giftBox.getSalePrice(),

                calculation.effectivePrice(),

                calculation.itemsTotalPrice(),

                calculation.savingsAmount(),

                calculation.savingsPercentage(),

                calculation.discountPercentage(),

                giftBox.getStatus(),

                giftBox.isFeatured(),

                giftBox.getPreparationDays(),

                calculation.effectivePreparationDays(),

                calculation.availableStock(),

                calculation.allItemsEligible(),

                calculation.inStock(),

                calculation.purchasable(),

                items.size(),

                totalQuantity,

                primaryImageUrl,

                images,

                itemResponses,

                giftBox.getCreatedAt(),

                giftBox.getUpdatedAt()
        );
    }

    // ==========================================
    // ITEM ELIGIBILITY
    // ==========================================

    public boolean isItemEligible(GiftBoxItem item) {

        return calculationService.isItemEligible(item);
    }
}