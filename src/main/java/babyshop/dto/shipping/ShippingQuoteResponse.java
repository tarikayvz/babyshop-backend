package babyshop.dto.shipping;

import java.math.BigDecimal;

public record ShippingQuoteResponse(

        Long shippingMethodId,

        Long carrierId,

        String carrierName,

        String carrierCode,

        String carrierLogoUrl,

        String shippingMethodName,

        String shippingMethodCode,

        BigDecimal eligibleSubtotal,

        BigDecimal originalShippingFee,

        BigDecimal shippingFee,

        BigDecimal shippingSavings,

        BigDecimal freeShippingThreshold,

        BigDecimal remainingForFreeShipping,

        boolean freeShipping,

        boolean freeShippingAvailable,

        boolean defaultMethod,

        int minDeliveryDays,

        int maxDeliveryDays,

        String currency

) {
}