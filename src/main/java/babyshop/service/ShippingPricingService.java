package babyshop.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.shipping.ShippingQuoteResponse;

import babyshop.entity.ShippingCarrier;
import babyshop.entity.ShippingMethod;

import babyshop.exception.ApiException;

import babyshop.repository.ShippingMethodRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ShippingPricingService {

    private static final BigDecimal ZERO =
            new BigDecimal("0.00");

    private final ShippingMethodRepository methodRepository;

    // ==========================================
    // CALCULATE ALL SHIPPING OPTIONS
    // ==========================================

    @Transactional(readOnly = true)
    public List<ShippingQuoteResponse> calculateAll(
            BigDecimal eligibleSubtotal
    ) {

        BigDecimal subtotal =
                validateSubtotal(eligibleSubtotal);

        return methodRepository

            .findByActiveTrueAndCarrier_ActiveTrueOrderBySortOrderAscNameAsc()

            .stream()

            .map(method -> calculate(method, subtotal))

            .toList();
    }

    // ==========================================
    // CALCULATE SELECTED METHOD
    // ==========================================

    @Transactional(readOnly = true)
    public ShippingQuoteResponse calculateByMethodId(

            Long methodId,

            BigDecimal eligibleSubtotal
    ) {

        ShippingMethod method = methodRepository

            .findAvailableById(methodId)

            .orElseThrow(this::methodUnavailable);

        return calculate(method, eligibleSubtotal);
    }

    // ==========================================
    // CALCULATE DEFAULT METHOD
    // ==========================================

    @Transactional(readOnly = true)
    public ShippingQuoteResponse calculateDefault(
            BigDecimal eligibleSubtotal
    ) {

        ShippingMethod method = methodRepository

            .findByDefaultMethodTrueAndActiveTrueAndCarrier_ActiveTrue()

            .orElseThrow(() -> new ApiException(

                HttpStatus.CONFLICT,

                "DEFAULT_SHIPPING_METHOD_NOT_FOUND",

                "Varsayilan gonderim yontemi bulunamadi"
            ));

        return calculate(method, eligibleSubtotal);
    }

    // ==========================================
    // CORE PRICE CALCULATION
    // ==========================================

    public ShippingQuoteResponse calculate(

            ShippingMethod method,

            BigDecimal eligibleSubtotal
    ) {

        if (!method.isAvailable()) {

            throw methodUnavailable();
        }

        BigDecimal subtotal =
                validateSubtotal(eligibleSubtotal);

        ShippingCarrier carrier =
                method.getCarrier();

        BigDecimal originalShippingFee =
                method.getPrice().setScale(
                    2,
                    RoundingMode.UNNECESSARY
                );

        BigDecimal threshold =
                method.getFreeShippingThreshold();

        boolean alwaysFree =
                method.isAlwaysFree();

        boolean hasThreshold =
                method.hasFreeShippingThreshold();

        boolean thresholdReached =

                hasThreshold

                && subtotal.compareTo(threshold) >= 0;

        boolean freeShipping =

                alwaysFree || thresholdReached;

        boolean freeShippingAvailable =

                alwaysFree || hasThreshold;

        BigDecimal shippingFee = freeShipping

                ? ZERO

                : originalShippingFee;

        BigDecimal shippingSavings =

                originalShippingFee.subtract(shippingFee);

        BigDecimal remainingForFreeShipping = null;

        if (freeShipping) {

            remainingForFreeShipping = ZERO;

        } else if (hasThreshold) {

            remainingForFreeShipping = threshold

                    .subtract(subtotal)

                    .max(ZERO);
        }

        return new ShippingQuoteResponse(

            method.getId(),

            carrier.getId(),

            carrier.getName(),

            carrier.getCode(),

            carrier.getLogoUrl(),

            method.getName(),

            method.getCode(),

            subtotal,

            originalShippingFee,

            shippingFee,

            shippingSavings,

            threshold,

            remainingForFreeShipping,

            freeShipping,

            freeShippingAvailable,

            method.isDefaultMethod(),

            method.getMinDeliveryDays(),

            method.getMaxDeliveryDays(),

            method.getCurrency()
        );
    }

    // ==========================================
    // HELPERS
    // ==========================================

    private BigDecimal validateSubtotal(
            BigDecimal subtotal
    ) {

        if (subtotal == null || subtotal.signum() < 0) {

            throw new ApiException(

                HttpStatus.BAD_REQUEST,

                "INVALID_SHIPPING_SUBTOTAL",

                "Kargo hesaplama tutari gecersiz"
            );
        }

        try {

            return subtotal.setScale(
                2,
                RoundingMode.UNNECESSARY
            );

        } catch (ArithmeticException exception) {

            throw new ApiException(

                HttpStatus.BAD_REQUEST,

                "INVALID_SHIPPING_SUBTOTAL_SCALE",

                "Kargo hesaplama tutari en fazla "
                    + "iki ondalik basamak icermelidir"
            );
        }
    }

    private ApiException methodUnavailable() {

        return new ApiException(

            HttpStatus.CONFLICT,

            "SHIPPING_METHOD_UNAVAILABLE",

            "Gonderim yontemi kullanilabilir degil"
        );
    }
}