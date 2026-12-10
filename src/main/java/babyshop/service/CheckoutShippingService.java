package babyshop.service;

import java.math.BigDecimal;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.cart.CartResponse;
import babyshop.dto.shipping.ShippingQuoteResponse;

import babyshop.entity.ShippingMethod;

import babyshop.exception.ApiException;

import babyshop.repository.ShippingMethodRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CheckoutShippingService {

    private final ShippingMethodRepository methodRepository;

    private final ShippingPricingService pricingService;

    private final ShippingConfigurationLockService lockService;

    // ==========================================
    // RESOLVE SHIPPING
    // ==========================================

    @Transactional(propagation = Propagation.MANDATORY)
    public ShippingSelection resolveShipping(

            Long shippingMethodId,

            CartResponse cart
    ) {

        lockService.lockConfiguration();

        ShippingMethod method;

        if (shippingMethodId == null) {

            method = methodRepository

                .findByDefaultMethodTrueAndActiveTrueAndCarrier_ActiveTrue()

                .orElseThrow(this::methodUnavailable);

        } else {

            method = methodRepository

                .findAvailableById(shippingMethodId)

                .orElseThrow(this::methodUnavailable);
        }

        BigDecimal eligibleSubtotal = cart.subtotal()

                .subtract(cart.discountAmount());

        ShippingQuoteResponse quote =
                pricingService.calculate(

                    method,

                    eligibleSubtotal
                );

        return new ShippingSelection(

            method,

            quote
        );
    }

    private ApiException methodUnavailable() {

        return new ApiException(

            HttpStatus.CONFLICT,

            "SHIPPING_METHOD_UNAVAILABLE",

            "Kullanilabilir gonderim yontemi bulunamadi"
        );
    }

    public record ShippingSelection(

            ShippingMethod method,

            ShippingQuoteResponse quote

    ) {
    }
}