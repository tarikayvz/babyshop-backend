package babyshop.service;

import java.util.List;
import java.util.Locale;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import org.springframework.http.HttpStatus;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.common.PageResponse;
import babyshop.dto.giftbox.*;

import babyshop.entity.GiftBox;
import babyshop.entity.GiftBoxItem;
import babyshop.entity.Product;
import babyshop.entity.ProductVariant;

import babyshop.enums.GiftBoxStatus;

import babyshop.exception.ApiException;

import babyshop.mapper.GiftBoxMapper;

import babyshop.repository.GiftBoxRepository;
import babyshop.repository.GiftBoxItemRepository;
import babyshop.repository.ProductRepository;
import babyshop.repository.ProductVariantRepository;

import babyshop.util.SlugUtils;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class GiftBoxService {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final int MAX_ITEMS = 30;

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final GiftBoxRepository giftBoxRepository;

    private final GiftBoxItemRepository itemRepository;

    private final ProductRepository productRepository;

    private final ProductVariantRepository variantRepository;

    private final GiftBoxMapper giftBoxMapper;

    // ==========================================
    // CREATE GIFT BOX
    // ==========================================

    @Transactional
    public GiftBoxResponse create(GiftBoxRequest request) {

        validatePrices(request);

        String slug = generateSlug(request.name());

        String sku = normalizeSku(request.sku());

        if (giftBoxRepository.existsBySlug(slug)) {

            throw conflict(

                    "GIFT_BOX_SLUG_EXISTS",

                    "Bu isimle bir hediye kutusu bulunmaktadır."
            );
        }

        if (giftBoxRepository.existsBySku(sku)

                || productRepository.existsBySku(sku)

                || variantRepository.existsBySku(sku)) {

            throw duplicateSku();
        }

        GiftBox giftBox = new GiftBox();

        applyRequest(giftBox, request);

        giftBox.setSlug(slug);

        giftBox.setSku(sku);

        giftBox.setStatus(GiftBoxStatus.DRAFT);

        GiftBox savedGiftBox =
                giftBoxRepository.saveAndFlush(giftBox);

        return giftBoxMapper.toResponse(

                savedGiftBox,

                List.of()
        );
    }

    // ==========================================
    // UPDATE GIFT BOX
    // ==========================================

    @Transactional
    public GiftBoxResponse update(

            Long giftBoxId,

            GiftBoxRequest request) {

        GiftBox giftBox = lockGiftBox(giftBoxId);

        validatePrices(request);

        String sku = normalizeSku(request.sku());

        if (giftBoxRepository
                .existsBySkuAndIdNot(sku, giftBoxId)

                || productRepository.existsBySku(sku)

                || variantRepository.existsBySku(sku)) {

            throw duplicateSku();
        }

        applyRequest(giftBox, request);

        giftBox.setSku(sku);

        GiftBox savedGiftBox =
                giftBoxRepository.saveAndFlush(giftBox);

        return mapGiftBox(savedGiftBox);
    }

    // ==========================================
    // GET ALL GIFT BOXES
    // ==========================================

    @Transactional(readOnly = true)
    public PageResponse<GiftBoxResponse> getAll(

            int page,

            int size) {

        if (page < 0 || size < 1 || size > 100) {

            throw badRequest(

                    "INVALID_PAGINATION",

                    "Geçersiz sayfalama parametreleri."
            );
        }

        PageRequest pageable = PageRequest.of(

                page,

                size,

                Sort.by(

                    Sort.Order.desc("createdAt"),

                    Sort.Order.desc("id")
                )
        );

        return PageResponse.from(

                giftBoxRepository

                    .findAll(pageable)

                    .map(this::mapGiftBox)
        );
    }

    // ==========================================
    // GET GIFT BOX BY ID
    // ==========================================

    @Transactional(readOnly = true)
    public GiftBoxResponse getById(Long giftBoxId) {

        return mapGiftBox(

                findGiftBox(giftBoxId)
        );
    }

    // ==========================================
    // ADD ITEM
    // ==========================================

    @Transactional
    public GiftBoxItemResponse addItem(

            Long giftBoxId,

            GiftBoxItemRequest request) {

        GiftBox giftBox = lockGiftBox(giftBoxId);

        requireDraft(giftBox);

        if (itemRepository.countByGiftBoxId(giftBoxId)
                >= MAX_ITEMS) {

            throw badRequest(

                    "GIFT_BOX_ITEM_LIMIT_EXCEEDED",

                    "Bir kutuya en fazla 30 farklı ürün eklenebilir."
            );
        }

        Product product = productRepository

                .findByIdForUpdate(request.productId())

                .orElseThrow(this::productNotFound);

        ProductVariant variant = resolveVariant(

                product,

                request.variantId()
        );

        if (variant == null) {

            if (itemRepository
                .existsByGiftBoxIdAndProductIdAndVariantIsNull(

                    giftBoxId,

                    product.getId()
                )) {

                throw duplicateItem();
            }

        } else {

            if (itemRepository
                .existsByGiftBoxIdAndVariantId(

                    giftBoxId,

                    variant.getId()
                )) {

                throw duplicateItem();
            }
        }

        GiftBoxItem item = new GiftBoxItem();

        item.setGiftBox(giftBox);

        item.setProduct(product);

        item.setVariant(variant);

        item.setQuantity(request.quantity());

        item.setSortOrder(request.sortOrder());

        validateItem(item);

        return giftBoxMapper.toItemResponse(

                itemRepository.saveAndFlush(item)
        );
    }

    // ==========================================
    // UPDATE ITEM
    // ==========================================

    @Transactional
    public GiftBoxItemResponse updateItem(

            Long giftBoxId,

            Long itemId,

            GiftBoxItemUpdateRequest request) {

        GiftBox giftBox = lockGiftBox(giftBoxId);

        requireDraft(giftBox);

        GiftBoxItem item = findItem(

                giftBoxId,

                itemId
        );

        item.setQuantity(request.quantity());

        item.setSortOrder(request.sortOrder());

        validateItem(item);

        return giftBoxMapper.toItemResponse(

                itemRepository.saveAndFlush(item)
        );
    }

    // ==========================================
    // GET ITEMS
    // ==========================================

    @Transactional(readOnly = true)
    public List<GiftBoxItemResponse> getItems(
            Long giftBoxId) {

        findGiftBox(giftBoxId);

        return itemRepository

                .findByGiftBoxIdOrderBySortOrderAscIdAsc(
                        giftBoxId
                )

                .stream()

                .map(giftBoxMapper::toItemResponse)

                .toList();
    }

    // ==========================================
    // REMOVE ITEM
    // ==========================================

    @Transactional
    public void removeItem(

            Long giftBoxId,

            Long itemId) {

        GiftBox giftBox = lockGiftBox(giftBoxId);

        requireDraft(giftBox);

        GiftBoxItem item = findItem(

                giftBoxId,

                itemId
        );

        itemRepository.delete(item);

        itemRepository.flush();
    }

    // ==========================================
    // CHANGE STATUS
    // ==========================================

    @Transactional
    public GiftBoxResponse changeStatus(

            Long giftBoxId,

            GiftBoxStatus status) {

        GiftBox giftBox = lockGiftBox(giftBoxId);

        List<GiftBoxItem> items = itemRepository

                .findByGiftBoxIdOrderBySortOrderAscIdAsc(
                        giftBoxId
                );

        if (status == GiftBoxStatus.ACTIVE) {

            if (items.isEmpty()) {

                throw conflict(

                        "GIFT_BOX_EMPTY",

                        "Boş hediye kutusu satışa açılamaz."
                );
            }

            for (GiftBoxItem item : items) {

                validateItem(item);
            }
        }

        giftBox.setStatus(status);

        GiftBox savedGiftBox =
                giftBoxRepository.saveAndFlush(giftBox);

        return giftBoxMapper.toResponse(

                savedGiftBox,

                items
        );
    }

    // ==========================================
    // RESOLVE VARIANT
    // ==========================================

    private ProductVariant resolveVariant(

            Product product,

            Long variantId) {

        if (product.isHasVariants()) {

            if (variantId == null) {

                throw badRequest(

                        "VARIANT_REQUIRED",

                        "Varyantlı ürün için varyant seçilmelidir."
                );
            }

            return variantRepository

                    .findByIdAndProductIdForUpdate(

                            variantId,

                            product.getId()
                    )

                    .orElseThrow(this::variantNotFound);
        }

        if (variantId != null) {

            throw badRequest(

                    "PRODUCT_HAS_NO_VARIANTS",

                    "Bu ürün varyantlı değildir."
            );
        }

        return null;
    }

    // ==========================================
    // VALIDATE ITEM
    // ==========================================

    private void validateItem(GiftBoxItem item) {

        if (!giftBoxMapper.isItemEligible(item)) {

            throw conflict(

                    "PRODUCT_NOT_GIFT_BOX_ELIGIBLE",

                    "Seçilen ürün veya varyant hediye kutusuna uygun değildir."
            );
        }
    }

    // ==========================================
    // REQUIRE DRAFT
    // ==========================================

    private void requireDraft(GiftBox giftBox) {

        if (giftBox.getStatus() != GiftBoxStatus.DRAFT) {

            throw conflict(

                    "GIFT_BOX_MUST_BE_DRAFT",

                    "Kutu içeriğini değiştirmek için kutu taslak durumunda olmalıdır."
            );
        }
    }

    // ==========================================
    // APPLY REQUEST
    // ==========================================

    private void applyRequest(

            GiftBox giftBox,

            GiftBoxRequest request) {

        giftBox.setName(request.name().trim());

        giftBox.setShortDescription(
                request.shortDescription()
        );

        giftBox.setDescription(request.description());

        giftBox.setPrice(request.price());

        giftBox.setSalePrice(request.salePrice());

        giftBox.setFeatured(request.featured());

        giftBox.setPreparationDays(
                request.preparationDays()
        );
    }

    // ==========================================
    // VALIDATE PRICES
    // ==========================================

    private void validatePrices(GiftBoxRequest request) {

        if (request.salePrice() != null

                && request.salePrice()
                    .compareTo(request.price()) >= 0) {

            throw badRequest(

                    "INVALID_SALE_PRICE",

                    "İndirimli fiyat normal fiyattan düşük olmalıdır."
            );
        }
    }

    // ==========================================
    // MAP GIFT BOX
    // ==========================================

    private GiftBoxResponse mapGiftBox(GiftBox giftBox) {

        List<GiftBoxItem> items = itemRepository

                .findByGiftBoxIdOrderBySortOrderAscIdAsc(
                        giftBox.getId()
                );

        return giftBoxMapper.toResponse(

                giftBox,

                items
        );
    }

    // ==========================================
    // FIND HELPERS
    // ==========================================

    private GiftBox findGiftBox(Long giftBoxId) {

        return giftBoxRepository

                .findById(giftBoxId)

                .orElseThrow(this::giftBoxNotFound);
    }

    private GiftBox lockGiftBox(Long giftBoxId) {

        return giftBoxRepository

                .findByIdForUpdate(giftBoxId)

                .orElseThrow(this::giftBoxNotFound);
    }

    private GiftBoxItem findItem(

            Long giftBoxId,

            Long itemId) {

        return itemRepository

                .findByIdAndGiftBoxId(

                        itemId,

                        giftBoxId
                )

                .orElseThrow(() -> new ApiException(

                        HttpStatus.NOT_FOUND,

                        "GIFT_BOX_ITEM_NOT_FOUND",

                        "Hediye kutusu ürünü bulunamadı."
                ));
    }

    // ==========================================
    // SLUG AND SKU
    // ==========================================

    private String generateSlug(String name) {

        String slug = SlugUtils.generate(name);

        if (slug.isBlank() || slug.length() > 250) {

            throw badRequest(

                    "INVALID_GIFT_BOX_NAME",

                    "Geçersiz hediye kutusu ismi."
            );
        }

        return slug;
    }

    private String normalizeSku(String sku) {

        return sku.trim().toUpperCase(Locale.ROOT);
    }

    // ==========================================
    // EXCEPTIONS
    // ==========================================

    private ApiException giftBoxNotFound() {

        return new ApiException(

                HttpStatus.NOT_FOUND,

                "GIFT_BOX_NOT_FOUND",

                "Hediye kutusu bulunamadı."
        );
    }

    private ApiException productNotFound() {

        return new ApiException(

                HttpStatus.NOT_FOUND,

                "PRODUCT_NOT_FOUND",

                "Ürün bulunamadı."
        );
    }

    private ApiException variantNotFound() {

        return new ApiException(

                HttpStatus.NOT_FOUND,

                "VARIANT_NOT_FOUND",

                "Ürün varyantı bulunamadı."
        );
    }

    private ApiException duplicateSku() {

        return conflict(

                "GIFT_BOX_SKU_EXISTS",

                "Bu SKU kodu zaten kullanılmaktadır."
        );
    }

    private ApiException duplicateItem() {

        return conflict(

                "GIFT_BOX_ITEM_EXISTS",

                "Bu ürün veya varyant kutuda zaten bulunmaktadır."
        );
    }

    private ApiException conflict(

            String code,

            String message) {

        return new ApiException(

                HttpStatus.CONFLICT,

                code,

                message
        );
    }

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