package babyshop.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.common.PageResponse;
import babyshop.dto.promotion.PromotionRequest;
import babyshop.dto.promotion.PromotionResponse;

import babyshop.entity.*;

import babyshop.enums.*;

import babyshop.exception.ApiException;

import babyshop.repository.*;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AdminPromotionService {

    private final PromotionRepository promotionRepository;
    private final PromotionProductRepository promotionProductRepository;
    private final PromotionCategoryRepository promotionCategoryRepository;
    private final PromotionUsageRepository usageRepository;

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    private final PromotionAccessService accessService;
    private final PromotionValidationService validationService;
    private final PromotionQueryService queryService;

    @Transactional
    public PromotionResponse createPromotion(
        Long adminId,
        PromotionRequest request
    ) {

        User admin = accessService.requireActiveAdmin(adminId);

        String code = validationService.validate(request, null);

        Promotion promotion = new Promotion();

        promotion.setCreatedBy(admin);
        promotion.setStatus(PromotionStatus.DRAFT);

        applyRequest(promotion, request, code);

        promotionRepository.saveAndFlush(promotion);

        saveScope(promotion, request);

        return queryService.toResponse(promotion);
    }

    @Transactional
    public PromotionResponse updatePromotion(
        Long adminId,
        Long promotionId,
        PromotionRequest request
    ) {

        accessService.requireActiveAdmin(adminId);

        Promotion promotion =
            accessService.lockPromotion(promotionId);

        if (
            promotion.isArchived()
            || promotion.isActive()
        ) {
            throw conflict(
                "PROMOTION_NOT_EDITABLE",
                "Aktif veya arsivlenmis kampanya duzenlenemez."
            );
        }

        long allocatedCount =
            usageRepository.countByPromotionIdAndStatusIn(
                promotionId,
                List.of(
                    PromotionUsageStatus.RESERVED,
                    PromotionUsageStatus.CONSUMED
                )
            );

        if (allocatedCount > 0) {
            throw conflict(
                "PROMOTION_ALREADY_USED",
                "Kullanim kaydi olan kampanya duzenlenemez."
            );
        }

        String code = validationService.validate(
            request, promotionId
        );

        applyRequest(promotion, request, code);

        promotionProductRepository.deleteByPromotionId(promotionId);
        promotionCategoryRepository.deleteByPromotionId(promotionId);

        promotionProductRepository.flush();
        promotionCategoryRepository.flush();

        promotionRepository.saveAndFlush(promotion);

        saveScope(promotion, request);

        return queryService.toResponse(promotion);
    }

    @Transactional
    public PromotionResponse activatePromotion(
        Long adminId,
        Long promotionId
    ) {

        accessService.requireActiveAdmin(adminId);

        Promotion promotion =
            accessService.lockPromotion(promotionId);

        if (promotion.isArchived()) {
            throw conflict(
                "PROMOTION_ARCHIVED",
                "Arsivlenmis kampanya aktif edilemez."
            );
        }

        if (promotion.isExpired(Instant.now())) {
            throw conflict(
                "PROMOTION_EXPIRED",
                "Suresi dolmus kampanya aktif edilemez."
            );
        }

        if (
            promotion.getScope() == PromotionScope.SELECTED_PRODUCTS
            && promotionProductRepository.countByPromotionId(
                promotionId
            ) == 0
        ) {
            throw conflict(
                "EMPTY_PROMOTION_SCOPE",
                "Kampanya urunleri bulunamadi."
            );
        }

        if (
            promotion.getScope() == PromotionScope.SELECTED_CATEGORIES
            && promotionCategoryRepository.countByPromotionId(
                promotionId
            ) == 0
        ) {
            throw conflict(
                "EMPTY_PROMOTION_SCOPE",
                "Kampanya kategorileri bulunamadi."
            );
        }

        return changeStatus(
            promotion,
            PromotionStatus.ACTIVE
        );
    }

    @Transactional
    public PromotionResponse deactivatePromotion(
        Long adminId,
        Long promotionId
    ) {

        accessService.requireActiveAdmin(adminId);

        Promotion promotion =
            accessService.lockPromotion(promotionId);

        if (promotion.isArchived()) {
            throw conflict(
                "PROMOTION_ARCHIVED",
                "Kampanya arsivlenmis."
            );
        }

        return changeStatus(
            promotion,
            PromotionStatus.INACTIVE
        );
    }

    @Transactional
    public PromotionResponse archivePromotion(
        Long adminId,
        Long promotionId
    ) {

        accessService.requireActiveAdmin(adminId);

        Promotion promotion =
            accessService.lockPromotion(promotionId);

        return changeStatus(
            promotion,
            PromotionStatus.ARCHIVED
        );
    }

    @Transactional(readOnly = true)
    public PromotionResponse getPromotion(
        Long adminId,
        Long promotionId
    ) {

        accessService.requireActiveAdmin(adminId);

        return queryService.toResponse(
            accessService.requirePromotion(promotionId)
        );
    }

    @Transactional(readOnly = true)
    public PageResponse<PromotionResponse> getPromotions(
        Long adminId,
        PromotionStatus status,
        PromotionType type,
        int page,
        int size
    ) {

        accessService.requireActiveAdmin(adminId);

        if (page < 0 || size < 1 || size > 100) {
            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "INVALID_PAGINATION",
                "Gecersiz sayfalama."
            );
        }

        PageRequest pageable = PageRequest.of(
            page,
            size,
            Sort.by(
                Sort.Direction.DESC,
                "createdAt",
                "id"
            )
        );

        Page<Promotion> result;

        if (status != null && type != null) {

            result = promotionRepository
                .findByStatusAndPromotionType(
                    status, type, pageable
                );

        } else if (status != null) {

            result = promotionRepository.findByStatus(
                status, pageable
            );

        } else if (type != null) {

            result = promotionRepository.findByPromotionType(
                type, pageable
            );

        } else {

            result = promotionRepository.findAll(pageable);
        }

        return PageResponse.from(
            result.map(queryService::toResponse)
        );
    }

    private PromotionResponse changeStatus(
        Promotion promotion,
        PromotionStatus status
    ) {

        if (promotion.getStatus() != status) {

            promotion.setStatus(status);

            promotionRepository.saveAndFlush(promotion);
        }

        return queryService.toResponse(promotion);
    }

    private void applyRequest(
        Promotion promotion,
        PromotionRequest request,
        String code
    ) {

        promotion.setName(request.name().strip());

        promotion.setDescription(
            request.description() == null
                ? null : request.description().strip()
        );

        promotion.setCode(code);
        promotion.setPromotionType(request.promotionType());
        promotion.setDiscountType(request.discountType());
        promotion.setDiscountValue(request.discountValue());

        promotion.setMinimumOrderAmount(
            request.minimumOrderAmount() == null
                ? BigDecimal.ZERO
                : request.minimumOrderAmount()
        );

        promotion.setMaximumDiscountAmount(
            request.maximumDiscountAmount()
        );

        promotion.setScope(request.scope());
        promotion.setStartsAt(request.startsAt());
        promotion.setEndsAt(request.endsAt());

        promotion.setTotalUsageLimit(request.totalUsageLimit());

        promotion.setPerCustomerUsageLimit(
            request.perCustomerUsageLimit()
        );

        promotion.setFirstOrderOnly(
            Boolean.TRUE.equals(request.firstOrderOnly())
        );

        promotion.setPriority(
            request.priority() == null
                ? 0 : request.priority()
        );
    }

    private void saveScope(
        Promotion promotion,
        PromotionRequest request
    ) {

        if (request.scope() == PromotionScope.SELECTED_PRODUCTS) {

            for (
                Product product :
                productRepository.findAllById(request.productIds())
            ) {

                PromotionProduct item = new PromotionProduct();

                item.setPromotion(promotion);
                item.setProduct(product);

                promotionProductRepository.save(item);
            }
        }

        if (request.scope() == PromotionScope.SELECTED_CATEGORIES) {

            for (
                Category category :
                categoryRepository.findAllById(request.categoryIds())
            ) {

                PromotionCategory item = new PromotionCategory();

                item.setPromotion(promotion);
                item.setCategory(category);

                promotionCategoryRepository.save(item);
            }
        }

        promotionProductRepository.flush();
        promotionCategoryRepository.flush();
    }

    private ApiException conflict(String code, String message) {

        return new ApiException(
            HttpStatus.CONFLICT,
            code,
            message
        );
    }
}