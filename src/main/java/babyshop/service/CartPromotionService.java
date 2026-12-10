package babyshop.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.cart.CartItemResponse;

import babyshop.dto.promotion.CartPromotionResponse;
import babyshop.dto.promotion.PromotionCartLine;
import babyshop.dto.promotion.PromotionValidationResponse;
import babyshop.dto.promotion.AppliedPromotionResponse;

import babyshop.entity.Cart;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CartPromotionService {

    private final CartPromotionLineService lineService;

    private final PromotionSelectionService selectionService;

    private static final BigDecimal ZERO =
        new BigDecimal("0.00");

    @Transactional(propagation = Propagation.MANDATORY)
    public CartPromotionResponse calculate(
        Cart cart,
        List<CartItemResponse> items
    ) {

        List<PromotionCartLine> lines =
            lineService.buildLines(items);

        PromotionValidationResponse result =
            selectionService.selectPromotion(
                cart.getUser().getId(),
                cart.getCouponCode(),
                lines
            ).orElse(null);

        AppliedPromotionResponse appliedPromotion =
            selectionService.toAppliedPromotion(result);

        BigDecimal discountAmount =
            appliedPromotion == null
                ? ZERO
                : appliedPromotion.discountAmount();

        boolean couponApplied =
            cart.getCouponCode() != null
            && result != null
            && result.valid();

        return new CartPromotionResponse(

            cart.getCouponCode(),

            appliedPromotion,

            result,

            discountAmount,

            couponApplied
        );
    }
}