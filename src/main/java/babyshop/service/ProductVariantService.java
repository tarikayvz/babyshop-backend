package babyshop.service;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.variant.ProductVariantRequest;
import babyshop.dto.variant.ProductVariantResponse;

import babyshop.entity.Product;
import babyshop.entity.ProductOption;
import babyshop.entity.ProductOptionValue;
import babyshop.entity.ProductVariant;

import babyshop.enums.ProductStatus;

import babyshop.exception.ApiException;

import babyshop.mapper.ProductVariantMapper;

import babyshop.repository.ProductRepository;
import babyshop.repository.ProductOptionRepository;
import babyshop.repository.ProductOptionValueRepository;
import babyshop.repository.ProductVariantRepository;
import babyshop.repository.GiftBoxRepository;
import babyshop.repository.OrderItemRepository;
import babyshop.repository.OrderItemComponentRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProductVariantService {

    private static final int MAX_VARIANTS = 200;

    private final ProductRepository productRepository;

    private final ProductOptionRepository optionRepository;

    private final ProductOptionValueRepository valueRepository;

    private final ProductVariantRepository variantRepository;

    private final ProductVariantMapper variantMapper;

    private final InventoryService inventoryService;

    private final GiftBoxRepository giftBoxRepository;

    private final OrderItemRepository orderItemRepository;

    private final OrderItemComponentRepository
            orderItemComponentRepository;

    // ==========================================
    // CREATE VARIANT
    // ==========================================

    @Transactional
    public ProductVariantResponse create(

            Long productId,

            ProductVariantRequest request) {

        Product product = lockProduct(productId);

        // ======================================
        // FIRST VARIANT VALIDATION
        // ======================================

        if (!product.isHasVariants()) {

            // Sipariş geçmişi kontrolü

            if (orderItemRepository.existsByProductId(
                    product.getId())

                    || orderItemComponentRepository
                        .existsByProductId(
                            product.getId()
                        )) {

                throw conflict(

                    "PRODUCT_HAS_ORDER_HISTORY",

                    "Sipariş geçmişi bulunan basit ürün "
                        + "varyantlı ürüne dönüştürülemez."
                );
            }

            // Ürün yayından kaldırılmış olmalı

            if (product.getStatus()
                    == ProductStatus.ACTIVE) {

                throw conflict(

                    "PRODUCT_MUST_BE_DRAFT",

                    "İlk varyant eklenmeden önce "
                        + "ürün yayından kaldırılmalıdır."
                );
            }

            // Ana ürün stoğu sıfır olmalı

            if (product.getStockQuantity() > 0) {

                throw conflict(

                    "PRODUCT_HAS_EXISTING_STOCK",

                    "Varyant oluşturmadan önce "
                        + "ana ürün stoğu sıfırlanmalıdır."
                );
            }
        }

        // ======================================
        // VARIANT LIMIT
        // ======================================

        if (variantRepository.countByProductId(productId)
                >= MAX_VARIANTS) {

            throw badRequest(

                "VARIANT_LIMIT_EXCEEDED",

                "Bir ürüne en fazla 200 varyant eklenebilir."
            );
        }

        validatePrices(request);

        String sku = normalizeSku(request.sku());

        // ======================================
        // SKU VALIDATION
        // ======================================

        if (variantRepository.existsBySku(sku)

                || productRepository.existsBySku(sku)

                || giftBoxRepository.existsBySku(sku)) {

            throw duplicateSku();
        }

        // ======================================
        // OPTION VALUES
        // ======================================

        Set<ProductOptionValue> values =
                resolveOptionValues(

                    productId,

                    request.optionValueIds()
                );

        String combinationKey =
                generateCombinationKey(values);

        if (variantRepository
                .existsByProductIdAndCombinationKey(

                    productId,

                    combinationKey
                )) {

            throw duplicateCombination();
        }

        // ======================================
        // CREATE VARIANT ENTITY
        // ======================================

        ProductVariant variant = new ProductVariant();

        variant.setProduct(product);

        variant.setSku(sku);

        variant.setCombinationKey(combinationKey);

        variant.setOptionValues(values);

        variant.setActive(true);

        applyRequest(variant, request);

        product.setHasVariants(true);

        productRepository.save(product);

        ProductVariant savedVariant =
                variantRepository.saveAndFlush(variant);

        // ======================================
        // RECORD INITIAL STOCK
        // ======================================

        inventoryService.recordInitialStock(

            product,

            savedVariant
        );

        return variantMapper.toResponse(savedVariant);
    }

    // ==========================================
    // UPDATE VARIANT
    // ==========================================

    @Transactional
    public ProductVariantResponse update(

            Long productId,

            Long variantId,

            ProductVariantRequest request) {

        Product product = lockProduct(productId);

        ProductVariant variant =
                findVariant(productId, variantId);

        validatePrices(request);

        String sku = normalizeSku(request.sku());

        if (variantRepository.existsBySkuAndIdNot(
                    sku,
                    variantId
                )

                || productRepository.existsBySku(sku)

                || giftBoxRepository.existsBySku(sku)) {

            throw duplicateSku();
        }

        Set<ProductOptionValue> values =
                resolveOptionValues(

                    productId,

                    request.optionValueIds()
                );

        String combinationKey =
                generateCombinationKey(values);

        if (!variant.getCombinationKey()
                .equals(combinationKey)) {

            throw conflict(

                "VARIANT_COMBINATION_IMMUTABLE",

                "Mevcut varyantın kombinasyonu değiştirilemez."
            );
        }

        int previousQuantity =
                variant.getStockQuantity();

        variant.setSku(sku);

        applyRequest(variant, request);

        ProductVariant savedVariant =
                variantRepository.saveAndFlush(variant);

        inventoryService.recordStockAdjustment(

            product,

            savedVariant,

            previousQuantity,

            savedVariant.getStockQuantity(),

            "Varyant güncellemesi sırasında stok düzeltildi."
        );

        return variantMapper.toResponse(savedVariant);
    }

    // ==========================================
    // LIST VARIANTS
    // ==========================================

    @Transactional(readOnly = true)
    public List<ProductVariantResponse> getVariants(
            Long productId) {

        if (!productRepository.existsById(productId)) {

            throw productNotFound();
        }

        return variantRepository

                .findByProductIdOrderByIdAsc(productId)

                .stream()

                .map(variantMapper::toResponse)

                .toList();
    }

    // ==========================================
    // GET VARIANT
    // ==========================================

    @Transactional(readOnly = true)
    public ProductVariantResponse getById(

            Long productId,

            Long variantId) {

        return variantMapper.toResponse(

            findVariant(productId, variantId)
        );
    }

    // ==========================================
    // CHANGE STATUS
    // ==========================================

    @Transactional
    public ProductVariantResponse changeStatus(

            Long productId,

            Long variantId,

            boolean active) {

        Product product = lockProduct(productId);

        ProductVariant variant =
                findVariant(productId, variantId);

        if (!active

                && variant.isActive()

                && product.getStatus()
                    == ProductStatus.ACTIVE) {

            long activeCount = variantRepository

                    .findByProductIdAndActiveTrueOrderByIdAsc(
                        productId
                    )

                    .size();

            if (activeCount <= 1) {

                throw conflict(

                    "LAST_ACTIVE_VARIANT",

                    "Yayındaki ürünün son aktif "
                        + "varyantı kapatılamaz."
                );
            }
        }

        variant.setActive(active);

        return variantMapper.toResponse(

            variantRepository.saveAndFlush(variant)
        );
    }

    // ==========================================
    // RESOLVE OPTION VALUES
    // ==========================================

    private Set<ProductOptionValue> resolveOptionValues(

            Long productId,

            List<Long> valueIds) {

        Set<Long> uniqueIds = new HashSet<>(valueIds);

        if (uniqueIds.size() != valueIds.size()) {

            throw badRequest(

                "DUPLICATE_OPTION_VALUES",

                "Aynı seçenek değeri tekrar kullanılamaz."
            );
        }

        List<ProductOption> options =
                optionRepository

                    .findByProductIdOrderBySortOrderAscIdAsc(
                        productId
                    );

        if (options.isEmpty()) {

            throw badRequest(

                "PRODUCT_HAS_NO_OPTIONS",

                "Önce ürün seçenekleri oluşturulmalıdır."
            );
        }

        List<ProductOptionValue> values =
                valueRepository.findAllById(uniqueIds);

        if (values.size() != uniqueIds.size()) {

            throw badRequest(

                "INVALID_OPTION_VALUES",

                "Geçersiz seçenek değeri mevcut."
            );
        }

        Set<Long> selectedOptionIds = new HashSet<>();

        for (ProductOptionValue value : values) {

            ProductOption option = value.getOption();

            if (!option.getProduct().getId()
                    .equals(productId)) {

                throw badRequest(

                    "OPTION_PRODUCT_MISMATCH",

                    "Seçenek değeri bu ürüne ait değil."
                );
            }

            if (!selectedOptionIds.add(option.getId())) {

                throw badRequest(

                    "MULTIPLE_VALUES_FOR_OPTION",

                    "Her seçenek türünden yalnızca "
                        + "bir değer seçilebilir."
                );
            }
        }

        Set<Long> requiredOptionIds = options.stream()

                .map(ProductOption::getId)

                .collect(Collectors.toSet());

        if (!selectedOptionIds.equals(requiredOptionIds)) {

            throw badRequest(

                "MISSING_OPTION_VALUES",

                "Tüm seçenek türleri için "
                    + "bir değer seçilmelidir."
            );
        }

        return new HashSet<>(values);
    }

    // ==========================================
    // COMBINATION KEY
    // ==========================================

    private String generateCombinationKey(
            Set<ProductOptionValue> values) {

        return values.stream()

                .map(ProductOptionValue::getId)

                .sorted()

                .map(String::valueOf)

                .collect(Collectors.joining("-"));
    }

    // ==========================================
    // APPLY REQUEST
    // ==========================================

    private void applyRequest(

            ProductVariant variant,

            ProductVariantRequest request) {

        variant.setPrice(request.price());

        variant.setSalePrice(request.salePrice());

        variant.setStockQuantity(
            request.stockQuantity()
        );
    }

    // ==========================================
    // VALIDATE PRICES
    // ==========================================

    private void validatePrices(
            ProductVariantRequest request) {

        if (request.salePrice() != null

                && request.salePrice()
                    .compareTo(request.price()) >= 0) {

            throw badRequest(

                "INVALID_SALE_PRICE",

                "İndirimli fiyat normal fiyattan "
                    + "düşük olmalıdır."
            );
        }
    }

    // ==========================================
    // NORMALIZE SKU
    // ==========================================

    private String normalizeSku(String sku) {

        return sku.trim()

                .toUpperCase(Locale.ROOT);
    }

    // ==========================================
    // LOCK PRODUCT
    // ==========================================

    private Product lockProduct(Long productId) {

        return productRepository

                .findByIdForUpdate(productId)

                .orElseThrow(this::productNotFound);
    }

    // ==========================================
    // FIND VARIANT
    // ==========================================

    private ProductVariant findVariant(

            Long productId,

            Long variantId) {

        return variantRepository

                .findByIdAndProductId(

                    variantId,

                    productId
                )

                .orElseThrow(() -> new ApiException(

                    HttpStatus.NOT_FOUND,

                    "VARIANT_NOT_FOUND",

                    "Ürün varyantı bulunamadı."
                ));
    }

    // ==========================================
    // EXCEPTIONS
    // ==========================================

    private ApiException productNotFound() {

        return new ApiException(

            HttpStatus.NOT_FOUND,

            "PRODUCT_NOT_FOUND",

            "Ürün bulunamadı."
        );
    }

    private ApiException duplicateSku() {

        return conflict(

            "SKU_ALREADY_EXISTS",

            "Bu SKU kodu zaten kullanılıyor."
        );
    }

    private ApiException duplicateCombination() {

        return conflict(

            "VARIANT_ALREADY_EXISTS",

            "Bu varyant kombinasyonu zaten mevcut."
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