package babyshop.service;

import java.net.URI;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import babyshop.exception.ApiException;

@Service
public class ShippingUrlService {

    private static final String TRACKING_PLACEHOLDER =
            "{trackingNumber}";

    public String normalizeHttpsUrl(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        String normalized = value.trim();

        URI uri;

        try {

            uri = URI.create(normalized);

        } catch (IllegalArgumentException exception) {

            throw invalidUrl();
        }

        if (!"https".equalsIgnoreCase(uri.getScheme())

                || uri.getHost() == null

                || uri.getUserInfo() != null

                || uri.getHost().isBlank()) {

            throw invalidUrl();
        }

        return normalized;
    }

    public String normalizeTrackingTemplate(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        String template = value.trim();

        int firstIndex =
                template.indexOf(TRACKING_PLACEHOLDER);

        int lastIndex =
                template.lastIndexOf(TRACKING_PLACEHOLDER);

        if (firstIndex < 0 || firstIndex != lastIndex) {

            throw new ApiException(

                HttpStatus.BAD_REQUEST,

                "INVALID_TRACKING_TEMPLATE",

                "Takip sablonu bir adet "
                    + "{trackingNumber} icermelidir"
            );
        }

        String sampleUrl = template.replace(

                TRACKING_PLACEHOLDER,

                "TEST123456"
        );

        normalizeHttpsUrl(sampleUrl);

        URI uri = URI.create(sampleUrl);

        if (uri.getRawAuthority().contains("TEST123456")) {

            throw new ApiException(

                HttpStatus.BAD_REQUEST,

                "INVALID_TRACKING_TEMPLATE",

                "Takip numarasi alan adinda kullanilamaz"
            );
        }

        return template;
    }

    private ApiException invalidUrl() {

        return new ApiException(

            HttpStatus.BAD_REQUEST,

            "INVALID_SHIPPING_URL",

            "Gecerli bir HTTPS baglantisi girilmelidir"
        );
    }
}