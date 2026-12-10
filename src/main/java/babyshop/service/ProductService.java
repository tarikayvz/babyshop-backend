package babyshop.service;

import java.util.Locale;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.common.PageResponse;
import babyshop.dto.product.ProductRequest;
import babyshop.dto.product.ProductResponse;

import babyshop.entity.Category;
import babyshop.entity.Product;

import babyshop.enums.ProductStatus;

import babyshop.exception.ApiException;

import babyshop.mapper.ProductMapper;

import babyshop.repository.CategoryRepository;
import babyshop.repository.ProductRepository;
import babyshop.repository.ProductVariantRepository;

import babyshop.util.SlugUtils;

import lombok.RequiredArgsConstructor;

import babyshop.repository.GiftBoxRepository;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final FavoriteNotificationService favoriteNotificationService;

    private final ProductRepository productRepository;

    private final CategoryRepository categoryRepository;

    private final ProductMapper productMapper;

    private final ProductVariantRepository variantRepository;
    
    private final InventoryService inventoryService;
    
    private final GiftBoxRepository giftBoxRepository;

    // ==========================================
    // CREATE
    // ==========================================

    @Transactional
    public ProductResponse create(ProductRequest request) {

        validatePrices(request);

        String slug = generateSlug(request.name());

        String sku = normalizeSku(request.sku());

        if (productRepository.existsBySlug(slug)) {

            throw duplicateSlug();
        }

        if (productRepository.existsBySku(sku)

                || variantRepository.existsBySku(sku)

                || giftBoxRepository.existsBySku(sku)) {

            throw duplicateSku();
        }

        Product product = new Product();

        applyRequest(product, request);

        product.setSlug(slug);

        product.setSku(sku);

        product.setStatus(ProductStatus.DRAFT);

        product.setHasVariants(false);

        Product savedProduct =
                productRepository.saveAndFlush(product);

        inventoryService.recordInitialStock(

                savedProduct,

                null
        );

        return productMapper.toResponse(savedProduct);
    }

    // ==========================================
    // UPDATE
    // ==========================================

    @Transactional
    public ProductResponse update(

            Long id,

            ProductRequest request) {

        Product product = lockProduct(id);

        validatePrices(request);

        String sku = normalizeSku(request.sku());

        if (productRepository.existsBySkuAndIdNot(sku, id)

                || variantRepository.existsBySku(sku)

                || giftBoxRepository.existsBySku(sku)) {

            throw duplicateSku();
        }

        java.math.BigDecimal previousPrice = favoriteNotificationService.effectivePrice(product);

        int previousQuantity =
                product.getStockQuantity();

        applyRequest(product, request);

        product.setSku(sku);

        Product savedProduct =
                productRepository.saveAndFlush(product);

        if (!savedProduct.isHasVariants()) {

            inventoryService.recordStockAdjustment(

                    savedProduct,

                    null,

                    previousQuantity,

                    savedProduct.getStockQuantity(),

                    "Ürün güncellemesi sırasında stok düzeltildi."
            );
        }

        favoriteNotificationService.priceChanged(savedProduct, previousPrice);
        return productMapper.toResponse(savedProduct);
    }

    // ==========================================
    // ADMIN LIST
    // ==========================================

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> getAll(
            int page,
            int size) {

        return PageResponse.from(

                productMapper.mapPage(productRepository.findAll(

                        createPageRequest(page, size)

                ), true)
        );
    }

    // ==========================================
    // ADMIN DETAIL
    // ==========================================

    @Transactional(readOnly = true)
    public ProductResponse getById(Long id) {

        return productMapper.toResponse(

                findProduct(id)
        );
    }

    // ==========================================
    // CHANGE STATUS
    // ==========================================

    @Transactional
    public ProductResponse changeStatus(
            Long id,
            ProductStatus status) {

        Product product = lockProduct(id);

        if (status == ProductStatus.ACTIVE) {

            // CATEGORY CONTROL

            if (!isCategoryActive(product.getCategory())) {

                throw new ApiException(

                        HttpStatus.BAD_REQUEST,

                        "CATEGORY_INACTIVE",

                        "Pasif kategorideki ürün yayınlanamaz."
                );
            }

            // ACTIVE VARIANT CONTROL

            if (product.isHasVariants()) {

                boolean hasActiveVariant =
                        !variantRepository
                            .findByProductIdAndActiveTrueOrderByIdAsc(
                                    product.getId()
                            )
                            .isEmpty();

                if (!hasActiveVariant) {

                    throw new ApiException(

                            HttpStatus.BAD_REQUEST,

                            "NO_ACTIVE_VARIANTS",

                            "Ürünün en az bir aktif varyantı olmalıdır."
                    );
                }
            }
        }

        product.setStatus(status);

        return productMapper.toResponse(

                productRepository.saveAndFlush(product)
        );
    }

    // ==========================================
    // APPLY REQUEST
    // ==========================================

    private void applyRequest(
            Product product,
            ProductRequest request) {

        Category category = categoryRepository

                .findById(request.categoryId())

                .orElseThrow(() -> new ApiException(

                        HttpStatus.NOT_FOUND,

                        "CATEGORY_NOT_FOUND",

                        "Kategori bulunamadı."
                ));

        if (product.getStatus() == ProductStatus.ACTIVE
                && !isCategoryActive(category)) {

            throw new ApiException(

                    HttpStatus.BAD_REQUEST,

                    "CATEGORY_INACTIVE",

                    "Aktif ürün pasif kategoriye taşınamaz."
            );
        }

        product.setCategory(category);

        product.setName(request.name().trim());
        product.setSeoTitle(request.seoTitle() == null || request.seoTitle().isBlank() ? null : request.seoTitle().trim());
        product.setSeoDescription(request.seoDescription() == null || request.seoDescription().isBlank() ? null : request.seoDescription().trim());

        product.setShortDescription(
                request.shortDescription()
        );

        product.setDescription(
                request.description()
        );

        product.setPrice(
                request.price()
        );

        product.setSalePrice(
                request.salePrice()
        );

        if (!product.isHasVariants()) {

            product.setStockQuantity(
                    request.stockQuantity()
            );
        }

        product.setFeatured(
                request.featured()
        );

        product.setGiftBoxEligible(
                request.giftBoxEligible()
        );

        product.setHandmade(
                request.handmade()
        );

        product.setPreparationDays(
                request.preparationDays()
        );
    }

    // ==========================================
    // CATEGORY CONTROL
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
    // PRICE VALIDATION
    // ==========================================

    private void validatePrices(ProductRequest request) {

        if (request.salePrice() != null

                && request.salePrice()
                    .compareTo(request.price()) >= 0) {

            throw new ApiException(

                    HttpStatus.BAD_REQUEST,

                    "INVALID_SALE_PRICE",

                    "İndirimli fiyat normal fiyattan düşük olmalıdır."
            );
        }
    }

    // ==========================================
    // FIND PRODUCT
    // ==========================================

    private Product findProduct(Long id) {

        return productRepository.findById(id)

                .orElseThrow(this::productNotFound);
    }

    // ==========================================
    // LOCK PRODUCT
    // ==========================================

    private Product lockProduct(Long id) {

        return productRepository.findByIdForUpdate(id)

                .orElseThrow(this::productNotFound);
    }

    // ==========================================
    // GENERATE SLUG
    // ==========================================

    private String generateSlug(String name) {

        String slug = SlugUtils.generate(name);

        if (slug.isBlank() || slug.length() > 250) {

            throw new ApiException(

                    HttpStatus.BAD_REQUEST,

                    "INVALID_PRODUCT_NAME",

                    "Geçersiz ürün adı."
            );
        }

        return slug;
    }

    // ==========================================
    // NORMALIZE SKU
    // ==========================================

    private String normalizeSku(String sku) {

        return sku.trim()
                .toUpperCase(Locale.ROOT);
    }

    // ==========================================
    // PAGINATION
    // ==========================================

    private PageRequest createPageRequest(
            int page,
            int size) {

        if (page < 0 || size < 1 || size > 100) {

            throw new ApiException(

                    HttpStatus.BAD_REQUEST,

                    "INVALID_PAGINATION",

                    "Geçersiz sayfalama parametreleri."
            );
        }

        return PageRequest.of(

                page,

                size,

                Sort.by(

                        Sort.Order.desc("createdAt"),

                        Sort.Order.desc("id")
                )
        );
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

    private ApiException duplicateSlug() {

        return new ApiException(

                HttpStatus.CONFLICT,

                "PRODUCT_SLUG_EXISTS",

                "Bu ürün adresi zaten kullanılıyor."
        );
    }

    private ApiException duplicateSku() {

        return new ApiException(

                HttpStatus.CONFLICT,

                "PRODUCT_SKU_EXISTS",

                "Bu ürün kodu zaten kullanılıyor."
        );
    }
}