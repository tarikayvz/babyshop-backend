package babyshop.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.cart.CartIssueResponse;
import babyshop.dto.cart.CartItemResponse;
import babyshop.dto.cart.CartItemComponentResponse;
import babyshop.dto.cart.CartResponse;

import babyshop.dto.promotion.CartPromotionResponse;

import babyshop.entity.Cart;
import babyshop.entity.CartItem;

import babyshop.enums.CartItemType;

import babyshop.mapper.CartItemMapper;

import babyshop.repository.CartItemRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CartPricingService {

    private static final BigDecimal ZERO =
        new BigDecimal("0.00");

    private final CartItemRepository cartItemRepository;

    private final CartItemMapper cartItemMapper;

    private final CartStockValidationService
        stockValidationService;

    private final CartPromotionService
        cartPromotionService;

    @Transactional(propagation = Propagation.MANDATORY)
    public CartResponse calculate(Cart cart) {

        List<CartItem> cartItems = cartItemRepository
            .findByCartIdOrderByCreatedAtAscIdAsc(
                cart.getId()
            );

        List<CartItemResponse> items =
            new ArrayList<>();

        List<CartIssueResponse> issues =
            new ArrayList<>();

        BigDecimal subtotal = ZERO;

        BigDecimal productDiscountAmount = ZERO;

        BigDecimal packagingFee = ZERO;

        BigDecimal totalPrice = ZERO;

        long totalQuantity = 0;

        long totalProductQuantity = 0;

        int preparationDays = 0;

        // CALCULATE CART ITEMS

        for (CartItem cartItem : cartItems) {

            CartItemResponse item =
                cartItemMapper.toResponse(cartItem);

            items.add(item);

            issues.addAll(item.issues());

            totalQuantity += item.quantity();

            totalProductQuantity +=
                calculateProductQuantity(item);

            if (
                !item.available()
                || item.totalPrice() == null
            ) {
                continue;
            }

            BigDecimal quantity =
                BigDecimal.valueOf(item.quantity());

            subtotal = subtotal.add(
                item.originalUnitPrice()
                    .multiply(quantity)
            );

            productDiscountAmount =
                productDiscountAmount.add(
                    item.discountAmount()
                );

            packagingFee = packagingFee.add(
                item.packagingFee()
            );

            totalPrice = totalPrice.add(
                item.totalPrice()
            );

            preparationDays = Math.max(
                preparationDays,
                item.preparationDays()
            );
        }

        // AGGREGATE STOCK VALIDATION

        issues.addAll(
            stockValidationService.getStockIssues(cart)
        );

        // PROMOTION CALCULATION

        CartPromotionResponse promotion =
            cartPromotionService.calculate(
                cart,
                items
            );

        BigDecimal promotionDiscountAmount =
            promotion.promotionDiscountAmount();

        BigDecimal discountAmount =
            productDiscountAmount.add(
                promotionDiscountAmount
            );

        totalPrice = totalPrice.subtract(
            promotionDiscountAmount
        );

        // INVALID COUPON VALIDATION

        if (
            cart.getCouponCode() != null
            && !promotion.couponApplied()
        ) {

            issues.add(new CartIssueResponse(

                promotion.validation() == null
                    ? "INVALID_COUPON"
                    : promotion.validation().errorCode(),

                promotion.validation() == null
                    ? "Kupon uygulanamadi."
                    : promotion.validation().message(),

                null,
                null,
                null,
                null,
                null
            ));
        }

        // TEMPORARY CHECKOUT PROTECTION
        // REMOVE AFTER ORDER INTEGRATION

       

        // CHECKOUT AVAILABILITY

        boolean empty = items.isEmpty();

        boolean checkoutAllowed =
            !empty
            && issues.isEmpty()
            && items.stream()
                .allMatch(CartItemResponse::available);

        // BUILD RESPONSE

        return new CartResponse(

            cart.getId(),

            items.size(),

            totalQuantity,

            totalProductQuantity,

            normalizeMoney(subtotal),

            normalizeMoney(discountAmount),

            normalizeMoney(packagingFee),

            normalizeMoney(totalPrice),

            preparationDays,

            empty,

            checkoutAllowed,

            List.copyOf(items),

            List.copyOf(issues),

            cart.getCreatedAt(),

            cart.getUpdatedAt(),

            normalizeMoney(productDiscountAmount),

            normalizeMoney(promotionDiscountAmount),

            promotion
        );
    }

    private long calculateProductQuantity(
        CartItemResponse item
    ) {

        if (item.itemType() == CartItemType.PRODUCT) {
            return item.quantity();
        }

        long componentQuantity = item.components()
            .stream()
            .mapToLong(
                CartItemComponentResponse::quantity
            )
            .sum();

        return componentQuantity * item.quantity();
    }

    private BigDecimal normalizeMoney(BigDecimal value) {

        return value.setScale(
            2,
            RoundingMode.HALF_UP
        );
    }
}