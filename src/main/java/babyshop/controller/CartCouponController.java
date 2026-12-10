package babyshop.controller;

import jakarta.validation.Valid;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import org.springframework.web.bind.annotation.*;

import babyshop.dto.cart.CartResponse;

import babyshop.dto.promotion.ApplyCouponRequest;
import babyshop.dto.promotion.PromotionValidationResponse;

import babyshop.service.CartCouponService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/customer/cart/coupon")
@RequiredArgsConstructor
public class CartCouponController {

    private final CartCouponService couponService;

    @PostMapping("/validate")
    public PromotionValidationResponse validate(
        @AuthenticationPrincipal Jwt jwt,
        @Valid @RequestBody ApplyCouponRequest request
    ) {

        return couponService.validateCoupon(
            Long.valueOf(jwt.getSubject()),
            request
        );
    }

    @PutMapping
    public CartResponse apply(
        @AuthenticationPrincipal Jwt jwt,
        @Valid @RequestBody ApplyCouponRequest request
    ) {

        return couponService.applyCoupon(
            Long.valueOf(jwt.getSubject()),
            request
        );
    }

    @DeleteMapping
    public CartResponse remove(
        @AuthenticationPrincipal Jwt jwt
    ) {

        return couponService.removeCoupon(
            Long.valueOf(jwt.getSubject())
        );
    }
}