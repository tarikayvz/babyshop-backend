package babyshop.dto.shipping;

import java.math.BigDecimal;
import java.util.List;

public record ShippingOptionsResponse(

        BigDecimal subtotal,

        BigDecimal discountAmount,

        BigDecimal eligibleSubtotal,

        BigDecimal packagingFee,

        BigDecimal cartTotal,

        Long defaultShippingMethodId,

        BigDecimal defaultShippingFee,

        BigDecimal estimatedTotal,

        boolean shippingAvailable,

        boolean checkoutAllowed,

        String currency,

        List<ShippingQuoteResponse> shippingOptions

) {
}