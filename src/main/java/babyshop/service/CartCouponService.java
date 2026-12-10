package babyshop.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.cart.CartResponse;

import babyshop.dto.promotion.ApplyCouponRequest;
import babyshop.dto.promotion.PromotionValidationResponse;

import babyshop.entity.Cart;

import babyshop.exception.ApiException;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CartCouponService {

    private final CartAccessService cartAccessService;

    private final CartPricingService cartPricingService;

    private final PromotionValidationService
        promotionValidationService;
    
    private final CartPromotionLineService lineService;

    private final CouponService couponService;

    @Transactional
    public CartResponse applyCoupon(
        Long userId,
        ApplyCouponRequest request
    ) {

        Cart cart = cartAccessService
            .getOrCreateLockedCart(userId);

        String code =
            promotionValidationService.normalizeCode(
                request.code()
            );

        if (
            code == null
            || !code.matches("[A-Z0-9_-]{3,50}")
        ) {

            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "INVALID_COUPON_CODE",
                "Gecersiz kupon kodu."
            );
        }

        cart.setCouponCode(code);

        CartResponse response =
            cartPricingService.calculate(cart);

        if (!response.promotion().couponApplied()) {

            PromotionValidationResponse validation =
                response.promotion().validation();

            throw new ApiException(
                HttpStatus.BAD_REQUEST,

                validation == null
                    ? "INVALID_COUPON"
                    : validation.errorCode(),

                validation == null
                    ? "Kupon uygulanamadi."
                    : validation.message()
            );
        }

        cartAccessService.touchCart(cart);

        return cartPricingService.calculate(cart);
    }

    @Transactional
    public CartResponse removeCoupon(Long userId) {

        Cart cart = cartAccessService
            .getOrCreateLockedCart(userId);

        if (cart.getCouponCode() != null) {

            cart.setCouponCode(null);

            cartAccessService.touchCart(cart);
        }

        return cartPricingService.calculate(cart);
    }

    @Transactional
    public PromotionValidationResponse validateCoupon(
        Long userId,
        ApplyCouponRequest request
    ) {

        Cart cart = cartAccessService
            .getOrCreateLockedCart(userId);

        CartResponse response =
            cartPricingService.calculate(cart);

        return couponService.validateCoupon(
            userId,
            request.code(),
            lineService.buildLines(response.items())
        );
    }
}