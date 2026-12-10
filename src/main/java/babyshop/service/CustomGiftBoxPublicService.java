package babyshop.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.data.domain.PageRequest;

import org.springframework.http.HttpStatus;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.common.PageResponse;

import babyshop.dto.customgiftbox.*;

import babyshop.entity.Category;
import babyshop.entity.CustomGiftBoxSettings;

import babyshop.exception.ApiException;

import babyshop.mapper.CustomGiftBoxProductMapper;

import babyshop.repository.CategoryRepository;
import babyshop.repository.ProductRepository;

import babyshop.repository.CustomGiftBoxSettingsRepository;
import babyshop.repository.CustomGiftBoxDiscountTierRepository;

import babyshop.specification.CustomGiftBoxProductSpecification;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CustomGiftBoxPublicService {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final Long SETTINGS_ID = 1L;

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final CustomGiftBoxSettingsRepository
            settingsRepository;

    private final CustomGiftBoxDiscountTierRepository
            tierRepository;

    private final ProductRepository productRepository;

    private final CategoryRepository categoryRepository;

    private final CustomGiftBoxProductMapper productMapper;

    // ==========================================
    // GET PUBLIC SETTINGS
    // ==========================================

    @Transactional(
        readOnly = true,
        isolation = Isolation.REPEATABLE_READ
    )
    public CustomGiftBoxPublicSettingsResponse getSettings() {

        CustomGiftBoxSettings settings =
                findSettings();

        List<CustomGiftBoxPublicTierResponse> tiers =

            settings.isEnabled()

                ? tierRepository

                    .findBySettingsIdAndActiveTrueOrderByMinQuantityAsc(
                        SETTINGS_ID
                    )

                    .stream()

                    .filter(tier ->

                        tier.getMinQuantity()
                            >= settings.getMinItems()

                        && tier.getMinQuantity()
                            <= settings.getMaxItems()
                    )

                    .map(tier ->

                        new CustomGiftBoxPublicTierResponse(

                            tier.getId(),

                            tier.getName(),

                            tier.getMinQuantity(),

                            tier.getDiscountPercentage()
                        )
                    )

                    .toList()

                : List.of();

        return new CustomGiftBoxPublicSettingsResponse(

                settings.isEnabled(),

                settings.getMinItems(),

                settings.getMaxItems(),

                settings.getPackagingFee(),

                settings.getPreparationDays(),

                settings.isAllowDiscountedProducts(),

                tiers
        );
    }

    // ==========================================
    // GET ELIGIBLE PRODUCTS
    // ==========================================

    @Transactional(
        readOnly = true,
        isolation = Isolation.REPEATABLE_READ
    )
    public PageResponse<CustomGiftBoxProductResponse> getProducts(

            CustomGiftBoxProductFilterRequest filter) {

        CustomGiftBoxSettings settings =
                findSettings();

        if (!settings.isEnabled()) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "CUSTOM_GIFT_BOX_DISABLED",

                "Kendi hediye kutunu oluştur sistemi kapalı."
            );
        }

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

            productRepository.findAll(

                CustomGiftBoxProductSpecification.filter(

                    filter,

                    visibleCategoryIds,

                    settings.isAllowDiscountedProducts()
                ),

                pageable

            ).map(product ->

                productMapper.toResponse(

                    product,

                    filter,

                    settings.isAllowDiscountedProducts()
                )
            )
        );
    }

    // ==========================================
    // VISIBLE CATEGORIES
    // ==========================================

    private Set<Long> resolveVisibleCategoryIds(

            Long requestedCategoryId) {

        List<Category> categories =

                categoryRepository

                    .findAllByOrderBySortOrderAscNameAsc();

        Set<Long> visibleCategoryIds =
                new HashSet<>();

        for (Category category : categories) {

            if (!isCategoryActive(category)) {

                continue;
            }

            if (requestedCategoryId == null

                    || belongsToCategory(

                        category,

                        requestedCategoryId
                    )) {

                visibleCategoryIds.add(

                    category.getId()
                );
            }
        }

        return visibleCategoryIds;
    }

    // ==========================================
    // CATEGORY ACTIVE CHECK
    // ==========================================

    private boolean isCategoryActive(

            Category category) {

        Category current = category;

        Set<Long> visited = new HashSet<>();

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

    // ==========================================
    // CATEGORY TREE CHECK
    // ==========================================

    private boolean belongsToCategory(

            Category category,

            Long categoryId) {

        Category current = category;

        Set<Long> visited = new HashSet<>();

        while (current != null) {

            if (!visited.add(current.getId())) {

                return false;
            }

            if (current.getId().equals(categoryId)) {

                return true;
            }

            current = current.getParent();
        }

        return false;
    }

    // ==========================================
    // VALIDATE FILTER
    // ==========================================

    private void validateFilter(

            CustomGiftBoxProductFilterRequest filter) {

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

                "Geçersiz sayfalama bilgisi."
            );
        }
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
}