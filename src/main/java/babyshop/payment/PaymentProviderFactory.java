package babyshop.payment;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;

import org.springframework.http.HttpStatus;

import org.springframework.stereotype.Component;

import babyshop.enums.PaymentProviderType;

import babyshop.exception.ApiException;

@Component
public class PaymentProviderFactory {

    // ==========================================
    // FIELDS
    // ==========================================

    private final Map<
            PaymentProviderType,
            PaymentProvider
    > providers;

    private final PaymentProviderType defaultProvider;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public PaymentProviderFactory(

            List<PaymentProvider> paymentProviders,

            @Value("${app.payment.provider:MOCK}")
            PaymentProviderType defaultProvider

    ) {

        this.providers =
                new EnumMap<>(PaymentProviderType.class);

        this.defaultProvider = defaultProvider;

        for (PaymentProvider provider : paymentProviders) {

            PaymentProvider previous = providers.putIfAbsent(

                    provider.getType(),

                    provider
            );

            if (previous != null) {

                throw new IllegalStateException(

                    "Duplicate payment provider: "

                    + provider.getType()
                );
            }
        }
    }

    // ==========================================
    // GET PROVIDER
    // ==========================================

    public PaymentProvider getProvider(
            PaymentProviderType type
    ) {

        PaymentProvider provider = providers.get(type);

        if (provider == null) {

            throw new ApiException(

                HttpStatus.SERVICE_UNAVAILABLE,

                "PAYMENT_PROVIDER_UNAVAILABLE",

                "Odeme saglayicisi kullanilabilir degil"
            );
        }

        return provider;
    }

    // ==========================================
    // GET DEFAULT PROVIDER
    // ==========================================

    public PaymentProvider getDefaultProvider() {

        return getProvider(defaultProvider);
    }

    // ==========================================
    // GET DEFAULT PROVIDER TYPE
    // ==========================================

    public PaymentProviderType getDefaultProviderType() {

        return defaultProvider;
    }

    // ==========================================
    // PROVIDER AVAILABILITY
    // ==========================================

    public boolean isAvailable(
            PaymentProviderType type
    ) {

        return providers.containsKey(type);
    }
}