package babyshop.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;

import org.springframework.stereotype.Service;

import babyshop.dto.cart.CartItemResponse;
import babyshop.dto.cart.CartItemComponentResponse;
import babyshop.dto.promotion.PromotionCartLine;

import babyshop.entity.Product;

import babyshop.enums.CartItemType;

import babyshop.repository.ProductRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CartPromotionLineService {

    private final ProductRepository productRepository;

    private static final BigDecimal ZERO =
        new BigDecimal("0.00");

    public List<PromotionCartLine> buildLines(
        List<CartItemResponse> items
    ) {

        Set<Long> productIds = new HashSet<>();

        for (CartItemResponse item : items) {

            if (!item.available()) {
                continue;
            }

            if (item.productId() != null) {
                productIds.add(item.productId());
            }

            for (
                CartItemComponentResponse component :
                item.components()
            ) {
                productIds.add(component.productId());
            }
        }

        Map<Long, Long> categories = new HashMap<>();

        for (
            Product product :
            productRepository.findAllById(productIds)
        ) {

            categories.put(
                product.getId(),
                product.getCategory() == null
                    ? null
                    : product.getCategory().getId()
            );
        }

        List<PromotionCartLine> lines = new ArrayList<>();

        for (CartItemResponse item : items) {

            if (
                !item.available()
                || item.totalPrice() == null
            ) {
                continue;
            }

            BigDecimal netAmount = item.totalPrice()
                .subtract(item.packagingFee())
                .max(ZERO)
                .setScale(2, RoundingMode.HALF_UP);

            if (netAmount.signum() <= 0) {
                continue;
            }

            if (item.itemType() == CartItemType.PRODUCT) {

                lines.add(new PromotionCartLine(
                    item.id(),
                    item.productId(),
                    categories.get(item.productId()),
                    netAmount
                ));

            } else {

                lines.addAll(
                    buildGiftBoxLines(
                        item,
                        netAmount,
                        categories
                    )
                );
            }
        }

        return List.copyOf(lines);
    }

    private List<PromotionCartLine> buildGiftBoxLines(
        CartItemResponse item,
        BigDecimal netAmount,
        Map<Long, Long> categories
    ) {

        List<CartItemComponentResponse> components =
            item.components();

        List<PromotionCartLine> lines = new ArrayList<>();

        BigDecimal componentTotal = components.stream()
            .map(CartItemComponentResponse::totalPrice)
            .reduce(ZERO, BigDecimal::add);

        if (componentTotal.signum() <= 0) {

            lines.add(new PromotionCartLine(
                item.id(),
                null,
                null,
                netAmount
            ));

            return lines;
        }

        BigDecimal cumulativeWeight = ZERO;
        BigDecimal allocatedAmount = ZERO;

        for (CartItemComponentResponse component : components) {

            cumulativeWeight = cumulativeWeight.add(
                component.totalPrice()
            );

            BigDecimal cumulativeAmount = netAmount
                .multiply(cumulativeWeight)
                .divide(
                    componentTotal,
                    2,
                    RoundingMode.DOWN
                );

            BigDecimal amount = cumulativeAmount
                .subtract(allocatedAmount);

            allocatedAmount = cumulativeAmount;

            lines.add(new PromotionCartLine(
                item.id(),
                component.productId(),
                categories.get(component.productId()),
                amount
            ));
        }

        return lines;
    }
}