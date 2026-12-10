package babyshop.service;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.cart.CartResponse;

import babyshop.dto.shipping.ShippingOptionsResponse;
import babyshop.dto.shipping.ShippingQuoteResponse;

import babyshop.exception.ApiException;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CustomerShippingService {

    private static final BigDecimal ZERO =
            new BigDecimal("0.00");

    private final CartService cartService;

    private final ShippingPricingService pricingService;

    // ==========================================
    // GET SHIPPING OPTIONS
    // ==========================================

    @Transactional
    public ShippingOptionsResponse getShippingOptions(
            Long userId
    ) {

        CartResponse cart =
                cartService.getCart(userId);

        BigDecimal eligibleSubtotal =
                calculateEligibleSubtotal(cart);

        List<ShippingQuoteResponse> options =
                pricingService.calculateAll(
                    eligibleSubtotal
                );

        ShippingQuoteResponse defaultOption = options

                .stream()

                .filter(ShippingQuoteResponse::defaultMethod)

                .findFirst()

                .orElse(null);

        Long defaultMethodId = null;

        BigDecimal defaultShippingFee = null;

        BigDecimal estimatedTotal = null;

        if (defaultOption != null) {

            defaultMethodId =
                    defaultOption.shippingMethodId();

            defaultShippingFee =
                    defaultOption.shippingFee();

            estimatedTotal = cart.totalPrice()

                    .add(defaultShippingFee);
        }

        boolean shippingAvailable =
                !options.isEmpty();

        boolean checkoutAllowed =

                cart.checkoutAllowed()

                && shippingAvailable;

        return new ShippingOptionsResponse(

            cart.subtotal(),

            cart.discountAmount(),

            eligibleSubtotal,

            cart.packagingFee(),

            cart.totalPrice(),

            defaultMethodId,

            defaultShippingFee,

            estimatedTotal,

            shippingAvailable,

            checkoutAllowed,

            "TRY",

            options
        );
    }

    // ==========================================
    // GET SELECTED SHIPPING QUOTE
    // ==========================================

    @Transactional
    public ShippingQuoteResponse getShippingQuote(

            Long userId,

            Long methodId
    ) {

        CartResponse cart =
                cartService.getCart(userId);

        if (!cart.checkoutAllowed()) {

            throw new ApiException(

                HttpStatus.CONFLICT,

                "CART_NOT_READY_FOR_CHECKOUT",

                "Sepet siparis olusturmaya uygun degil"
            );
        }

        BigDecimal eligibleSubtotal =
                calculateEligibleSubtotal(cart);

        return pricingService.calculateByMethodId(

            methodId,

            eligibleSubtotal
        );
    }

    // ==========================================
    // ELIGIBLE SUBTOTAL
    // ==========================================

    private BigDecimal calculateEligibleSubtotal(
            CartResponse cart
    ) {

        return cart.subtotal()

                .subtract(cart.discountAmount())

                .max(ZERO);
    }
}