package babyshop.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.common.PageResponse;
import babyshop.dto.promotion.PromotionUsageResponse;

import babyshop.entity.PromotionUsage;
import babyshop.enums.PromotionUsageStatus;

import babyshop.exception.ApiException;

import babyshop.mapper.PromotionUsageMapper;

import babyshop.repository.PromotionRepository;
import babyshop.repository.PromotionUsageRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PromotionUsageQueryService {

    private final PromotionRepository promotionRepository;

    private final PromotionUsageRepository usageRepository;

    private final PromotionUsageMapper usageMapper;

    @Transactional(readOnly = true)
    public PageResponse<PromotionUsageResponse> getUsages(

            Long promotionId,

            PromotionUsageStatus status,

            int page,

            int size) {

        if (!promotionRepository.existsById(promotionId)) {

            throw new ApiException(
                HttpStatus.NOT_FOUND,
                "PROMOTION_NOT_FOUND",
                "Kampanya bulunamadi"
            );
        }

        if (page < 0 || size < 1 || size > 100) {

            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "INVALID_PAGINATION",
                "Sayfalama bilgileri gecersiz"
            );
        }

        Pageable pageable = PageRequest.of(
            page,
            size,
            Sort.by(
                Sort.Direction.DESC,
                "createdAt",
                "id"
            )
        );

        Page<PromotionUsage> usages;

        if (status == null) {

            usages = usageRepository.findByPromotionId(
                promotionId,
                pageable
            );

        } else {

            usages = usageRepository.findByPromotionIdAndStatus(
                promotionId,
                status,
                pageable
            );
        }

        return PageResponse.from(
            usages.map(usageMapper::toResponse)
        );
    }

    @Transactional(readOnly = true)
    public PromotionUsageResponse getOrderUsage(Long orderId) {

        PromotionUsage usage = usageRepository
            .findByOrderId(orderId)
            .orElseThrow(() ->
                new ApiException(
                    HttpStatus.NOT_FOUND,
                    "PROMOTION_USAGE_NOT_FOUND",
                    "Siparise ait kampanya kullanimi bulunamadi"
                )
            );

        return usageMapper.toResponse(usage);
    }
}