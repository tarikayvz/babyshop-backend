package babyshop.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.cart.CartResponse;
import babyshop.dto.promotion.AppliedPromotionResponse;
import babyshop.dto.promotion.PromotionCartLine;

import babyshop.entity.Promotion;

import babyshop.repository.PromotionRepository;
import babyshop.repository.PromotionProductRepository;
import babyshop.repository.PromotionCategoryRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PromotionAllocationService {

    private static final BigDecimal ZERO =
        new BigDecimal("0.00");

    private final PromotionRepository promotionRepository;

    private final PromotionProductRepository productRepository;

    private final PromotionCategoryRepository categoryRepository;

    private final CartPromotionLineService lineService;

    @Transactional(propagation = Propagation.MANDATORY)
    public Map<Long, BigDecimal> allocate(CartResponse cart) {

        AppliedPromotionResponse applied =
            cart.promotion().appliedPromotion();

        if (applied == null) {
            return Map.of();
        }

        Promotion promotion = promotionRepository
            .findById(applied.promotionId())
            .orElseThrow();

        Set<Long> productIds = new HashSet<>();

        Set<Long> categoryIds = new HashSet<>();

        switch (promotion.getScope()) {

            case SELECTED_PRODUCTS ->
                productIds.addAll(
                    productRepository.findProductIds(
                        promotion.getId()
                    )
                );

            case SELECTED_CATEGORIES ->
                categoryIds.addAll(
                    categoryRepository.findCategoryIds(
                        promotion.getId()
                    )
                );

            case ALL_PRODUCTS -> {
            }
        }

        List<PromotionCartLine> eligibleLines =
            lineService.buildLines(cart.items())
                .stream()
                .filter(line -> line.netAmount().signum() > 0)
                .filter(line -> switch (promotion.getScope()) {

                    case ALL_PRODUCTS -> true;

                    case SELECTED_PRODUCTS ->
                        productIds.contains(line.productId());

                    case SELECTED_CATEGORIES ->
                        categoryIds.contains(line.categoryId());
                })
                .toList();

        BigDecimal eligibleTotal = eligibleLines.stream()
            .map(PromotionCartLine::netAmount)
            .reduce(ZERO, BigDecimal::add);

        BigDecimal discount = applied.discountAmount();

        if (
            eligibleTotal.signum() <= 0
            || eligibleTotal.compareTo(
                applied.eligibleAmount()
            ) != 0
            || discount.signum() <= 0
            || discount.compareTo(eligibleTotal) > 0
        ) {

            throw new IllegalStateException(
                "Kampanya dagitim tutari tutarsiz."
            );
        }

        Map<Long, BigDecimal> allocations =
            new HashMap<>();

        BigDecimal cumulativeAmount = ZERO;

        BigDecimal allocatedDiscount = ZERO;

        for (PromotionCartLine line : eligibleLines) {

            cumulativeAmount = cumulativeAmount.add(
                line.netAmount()
            );

            BigDecimal cumulativeDiscount = discount
                .multiply(cumulativeAmount)
                .divide(
                    eligibleTotal,
                    2,
                    RoundingMode.DOWN
                );

            BigDecimal lineDiscount =
                cumulativeDiscount.subtract(
                    allocatedDiscount
                );

            allocations.merge(
                line.cartItemId(),
                lineDiscount,
                BigDecimal::add
            );

            allocatedDiscount = cumulativeDiscount;
        }

        if (allocatedDiscount.compareTo(discount) != 0) {

            throw new IllegalStateException(
                "Kampanya indirimi tam dagitilamadi."
            );
        }

        return Map.copyOf(allocations);
    }
}