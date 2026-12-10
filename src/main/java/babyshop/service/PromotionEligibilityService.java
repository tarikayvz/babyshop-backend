package babyshop.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.HashSet;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.promotion.PromotionCartLine;
import babyshop.dto.promotion.PromotionValidationResponse;

import babyshop.entity.Promotion;

import babyshop.enums.OrderStatus;
import babyshop.enums.PromotionUsageStatus;

import babyshop.repository.*;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PromotionEligibilityService {

    private final PromotionProductRepository productRepository;
    private final PromotionCategoryRepository categoryRepository;
    private final PromotionUsageRepository usageRepository;
    private final OrderRepository orderRepository;

    private static final List<PromotionUsageStatus>
        ALLOCATED_STATUSES = List.of(
            PromotionUsageStatus.RESERVED,
            PromotionUsageStatus.CONSUMED
        );

    public String validateEligibility(
        Promotion promotion,
        Long userId,
        Instant now
    ) {

        if (!promotion.isAvailable(now)) {
            return "PROMOTION_NOT_AVAILABLE";
        }

        if (promotion.getTotalUsageLimit() != null) {

            long used =
                usageRepository.countByPromotionIdAndStatusIn(
                    promotion.getId(),
                    ALLOCATED_STATUSES
                );

            if (used >= promotion.getTotalUsageLimit()) {
                return "PROMOTION_USAGE_LIMIT_REACHED";
            }
        }

        if (promotion.getPerCustomerUsageLimit() != null) {

            long used =
                usageRepository.countByPromotionIdAndUserIdAndStatusIn(
                    promotion.getId(),
                    userId,
                    ALLOCATED_STATUSES
                );

            if (used >= promotion.getPerCustomerUsageLimit()) {
                return "CUSTOMER_USAGE_LIMIT_REACHED";
            }
        }

        if (promotion.isFirstOrderOnly()) {

            boolean hasOrder =
                orderRepository.existsByUserIdAndStatusNotIn(
                    userId,
                    List.of(
                        OrderStatus.CANCELLED,
                        OrderStatus.EXPIRED
                    )
                );

            if (hasOrder) {
                return "FIRST_ORDER_ONLY";
            }
        }

        return null;
    }

    public BigDecimal calculateEligibleAmount(
        Promotion promotion,
        List<PromotionCartLine> lines
    ) {

        Set<Long> productIds = new HashSet<>();
        Set<Long> categoryIds = new HashSet<>();

        switch (promotion.getScope()) {

            case SELECTED_PRODUCTS -> productIds.addAll(
                productRepository.findProductIds(promotion.getId())
            );

            case SELECTED_CATEGORIES -> categoryIds.addAll(
                categoryRepository.findCategoryIds(promotion.getId())
            );

            case ALL_PRODUCTS -> {
            }
        }

        BigDecimal total = BigDecimal.ZERO;

        for (PromotionCartLine line : lines) {

            boolean eligible = switch (promotion.getScope()) {

                case ALL_PRODUCTS -> true;

                case SELECTED_PRODUCTS ->
                    productIds.contains(line.productId());

                case SELECTED_CATEGORIES ->
                    categoryIds.contains(line.categoryId());
            };

            if (eligible) {
                total = total.add(line.netAmount());
            }
        }

        return total;
    }
}