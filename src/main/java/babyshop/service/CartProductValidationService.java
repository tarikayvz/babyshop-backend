package babyshop.service;

import java.util.HashSet;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.entity.Category;
import babyshop.entity.Product;
import babyshop.entity.ProductVariant;

import babyshop.enums.ProductStatus;

import babyshop.exception.ApiException;

import babyshop.repository.ProductRepository;
import babyshop.repository.ProductVariantRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CartProductValidationService {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final ProductRepository productRepository;

    private final ProductVariantRepository variantRepository;

    // ==========================================
    // FIND PRODUCT
    // ==========================================

    @Transactional(propagation = Propagation.MANDATORY)
    public Product findAvailableProduct(Long productId) {

        Product product = productRepository

                .findById(productId)

                .orElseThrow(() -> new ApiException(

                    HttpStatus.NOT_FOUND,

                    "PRODUCT_NOT_FOUND",

                    "Ürün bulunamadı."
                ));

        validateProduct(product);

        return product;
    }

    // ==========================================
    // VALIDATE PRODUCT
    // ==========================================

    public void validateProduct(Product product) {

        if (product.getStatus() != ProductStatus.ACTIVE) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "PRODUCT_NOT_AVAILABLE",

                "Ürün şu anda satışa açık değil."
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

    @Transactional(propagation = Propagation.MANDATORY)
    public ProductVariant resolveVariant(

            Product product,

            Long variantId) {

        if (!product.isHasVariants()) {

            if (variantId != null) {

                throw new ApiException(

                    HttpStatus.BAD_REQUEST,

                    "PRODUCT_HAS_NO_VARIANTS",

                    "Bu ürünün varyantı bulunmuyor."
                );
            }

            return null;
        }

        if (variantId == null) {

            throw new ApiException(

                HttpStatus.BAD_REQUEST,

                "VARIANT_REQUIRED",

                "Lütfen ürün seçeneklerini belirleyiniz."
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

                "VARIANT_NOT_AVAILABLE",

                "Seçilen ürün varyantı satışa açık değil."
            );
        }

        return variant;
    }

    // ==========================================
    // GET AVAILABLE STOCK
    // ==========================================

    public int getAvailableStock(

            Product product,

            ProductVariant variant) {

        return variant != null

                ? variant.getStockQuantity()

                : product.getStockQuantity();
    }

    // ==========================================
    // VALIDATE STOCK
    // ==========================================

    public void validateStock(

            Product product,

            ProductVariant variant,

            long requiredQuantity) {

        if (requiredQuantity < 1) {

            throw new ApiException(

                HttpStatus.BAD_REQUEST,

                "INVALID_QUANTITY",

                "Ürün adedi en az 1 olmalıdır."
            );
        }

        int availableStock = getAvailableStock(

                product,

                variant
        );

        if (requiredQuantity > availableStock) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "INSUFFICIENT_STOCK",

                product.getName()

                    + " ürünü için yeterli stok bulunmuyor. "

                    + "Mevcut stok: "

                    + availableStock
            );
        }
    }

    // ==========================================
    // CATEGORY VALIDATION
    // ==========================================

    private boolean isCategoryActive(Category category) {

        if (category == null) {

            return false;
        }

        Set<Long> visited = new HashSet<>();

        Category current = category;

        while (current != null) {

            if (!visited.add(current.getId())) {

                return false;
            }

            if (!current.isActive()) {

                return false;
            }

            current = current.getParent();
        }

        return true;
    }
}