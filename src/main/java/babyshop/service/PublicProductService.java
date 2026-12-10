package babyshop.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.data.domain.PageRequest;

import org.springframework.http.HttpStatus;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.common.PageResponse;

import babyshop.dto.product.ProductFilterRequest;
import babyshop.dto.product.ProductResponse;

import babyshop.entity.Category;
import babyshop.entity.Product;

import babyshop.enums.ProductStatus;

import babyshop.exception.ApiException;

import babyshop.mapper.ProductMapper;

import babyshop.repository.CategoryRepository;
import babyshop.repository.ProductRepository;

import babyshop.specification.ProductSpecification;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PublicProductService {

    private final ProductRepository productRepository;

    private final CategoryRepository categoryRepository;

    private final ProductMapper productMapper;

    // ==========================================
    // LIST PRODUCTS
    // ==========================================

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> getProducts(
            ProductFilterRequest filter) {

        validateFilter(filter);

        Set<Long> visibleCategoryIds =
                resolveVisibleCategoryIds(
                    filter.categoryId()
                );

        PageRequest pageable = PageRequest.of(
                filter.page(),
                filter.size()
        );

        return PageResponse.from(

                productMapper.mapPage(productRepository.findAll(

                    ProductSpecification.filter(
                        filter,
                        visibleCategoryIds
                    ),

                    pageable

                ), false)
        );
    }

    // ==========================================
    // PRODUCT DETAIL
    // ==========================================

    @Transactional(readOnly = true)
    public ProductResponse getBySlug(String slug) {

        Product product = productRepository
                .findBySlug(slug)
                .orElseThrow(this::productNotFound);

        if (product.getStatus() != ProductStatus.ACTIVE

                || !isCategoryActive(
                    product.getCategory()
                )) {

            throw productNotFound();
        }

        return productMapper.toPublicResponse(product);
    }

    // ==========================================
    // VISIBLE CATEGORIES
    // ==========================================

    private Set<Long> resolveVisibleCategoryIds(
            Long categoryId) {

        List<Category> categories =
                categoryRepository
                    .findAllByOrderBySortOrderAscNameAsc();

        Set<Long> result = new HashSet<>();

        for (Category category : categories) {

            if (!isCategoryActive(category)) {

                continue;
            }

            if (categoryId == null

                    || belongsToCategory(
                        category,
                        categoryId
                    )) {

                result.add(category.getId());
            }
        }

        return result;
    }

    private boolean belongsToCategory(
            Category category,
            Long categoryId) {

        Category current = category;

        while (current != null) {

            if (current.getId().equals(categoryId)) {

                return true;
            }

            current = current.getParent();
        }

        return false;
    }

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
    // FILTER VALIDATION
    // ==========================================

    private void validateFilter(
            ProductFilterRequest filter) {

        if (filter.minPrice() != null

                && filter.maxPrice() != null

                && filter.minPrice()
                    .compareTo(filter.maxPrice()) > 0) {

            throw new ApiException(

                    HttpStatus.BAD_REQUEST,

                    "INVALID_PRICE_RANGE",

                    "Minimum fiyat maksimum fiyattan büyük olamaz."
            );
        }

        if (filter.page() < 0

                || filter.size() < 1

                || filter.size() > 100) {

            throw new ApiException(

                    HttpStatus.BAD_REQUEST,

                    "INVALID_PAGINATION",

                    "Geçersiz sayfalama parametreleri."
            );
        }
    }

    private ApiException productNotFound() {

        return new ApiException(

                HttpStatus.NOT_FOUND,

                "PRODUCT_NOT_FOUND",

                "Ürün bulunamadı."
        );
    }
}