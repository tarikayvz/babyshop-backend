package babyshop.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.promotion.PromotionResponse;

import babyshop.entity.Promotion;

import babyshop.enums.PromotionUsageStatus;

import babyshop.mapper.PromotionMapper;

import babyshop.repository.PromotionProductRepository;
import babyshop.repository.PromotionCategoryRepository;
import babyshop.repository.PromotionUsageRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PromotionQueryService {

    private final PromotionProductRepository productRepository;
    private final PromotionCategoryRepository categoryRepository;
    private final PromotionUsageRepository usageRepository;
    private final PromotionMapper promotionMapper;

    public PromotionResponse toResponse(Promotion promotion) {

        Long id = promotion.getId();

        return promotionMapper.toResponse(
            promotion,
            productRepository.findProductIds(id),
            categoryRepository.findCategoryIds(id),
            usageRepository.countByPromotionIdAndStatus(
                id, PromotionUsageStatus.RESERVED
            ),
            usageRepository.countByPromotionIdAndStatus(
                id, PromotionUsageStatus.CONSUMED
            ),
            usageRepository.countByPromotionIdAndStatus(
                id, PromotionUsageStatus.RELEASED
            )
        );
    }
}