package babyshop.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.data.domain.PageRequest;

import org.springframework.http.HttpStatus;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.common.PageResponse;

import babyshop.dto.giftbox.GiftBoxFilterRequest;
import babyshop.dto.giftbox.GiftBoxResponse;
import babyshop.dto.giftbox.GiftBoxCalculation;

import babyshop.entity.Category;
import babyshop.entity.GiftBox;
import babyshop.entity.GiftBoxItem;

import babyshop.enums.GiftBoxStatus;

import babyshop.exception.ApiException;

import babyshop.mapper.GiftBoxMapper;

import babyshop.repository.CategoryRepository;
import babyshop.repository.GiftBoxRepository;
import babyshop.repository.GiftBoxItemRepository;

import babyshop.specification.GiftBoxSpecification;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PublicGiftBoxService {

    private final GiftBoxRepository giftBoxRepository;

    private final GiftBoxItemRepository itemRepository;

    private final CategoryRepository categoryRepository;

    private final GiftBoxMapper giftBoxMapper;

    private final GiftBoxCalculationService calculationService;

    // ==========================================
    // GET GIFT BOXES
    // ==========================================

    @Transactional(readOnly = true)
    public PageResponse<GiftBoxResponse> getGiftBoxes(

            GiftBoxFilterRequest filter) {

        validateFilter(filter);

        Set<Long> visibleCategoryIds =
                resolveVisibleCategoryIds();

        PageRequest pageable = PageRequest.of(

                filter.page(),

                filter.size()
        );

        var page = giftBoxRepository.findAll(
            GiftBoxSpecification.filter(filter, visibleCategoryIds), pageable);
        if (page.isEmpty()) {
            return PageResponse.from(page.map(this::mapGiftBox));
        }
        var ids = page.getContent().stream().map(GiftBox::getId).toList();
        var itemsByBox = itemRepository.findForGiftBoxIds(ids).stream()
            .collect(java.util.stream.Collectors.groupingBy(
                item -> item.getGiftBox().getId()));
        return PageResponse.from(page.map(box -> giftBoxMapper.toResponse(
            box, itemsByBox.getOrDefault(box.getId(), List.of()))));
    }

    // ==========================================
    // GET BY SLUG
    // ==========================================

    @Transactional(readOnly = true)
    public GiftBoxResponse getBySlug(String slug) {

        GiftBox giftBox = giftBoxRepository

                .findBySlug(slug)

                .orElseThrow(this::giftBoxNotFound);

        if (giftBox.getStatus()
                != GiftBoxStatus.ACTIVE) {

            throw giftBoxNotFound();
        }

        List<GiftBoxItem> items = itemRepository

                .findByGiftBoxIdOrderBySortOrderAscIdAsc(

                    giftBox.getId()
                );

        GiftBoxCalculation calculation =

                calculationService.calculate(

                    giftBox,

                    items
                );

        if (!calculation.allItemsEligible()) {

            throw giftBoxNotFound();
        }

        return giftBoxMapper.toResponse(

                giftBox,

                items
        );
    }

    // ==========================================
    // VISIBLE CATEGORIES
    // ==========================================

    private Set<Long> resolveVisibleCategoryIds() {

        List<Category> categories = categoryRepository

                .findAllByOrderBySortOrderAscNameAsc();

        Set<Long> visibleIds = new HashSet<>();

        for (Category category : categories) {

            if (isCategoryActive(category)) {

                visibleIds.add(category.getId());
            }
        }

        return visibleIds;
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
    // VALIDATE FILTER
    // ==========================================

    private void validateFilter(

            GiftBoxFilterRequest filter) {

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
}