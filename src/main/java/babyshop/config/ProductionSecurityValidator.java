package babyshop.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;

import java.util.Arrays;
import java.util.Base64;

@Component
@Profile({"prod", "production"})
public class ProductionSecurityValidator {

    @Value("${app.jwt.secret}")
    private String jwtSecret;

    @Value("${app.payment.provider:MOCK}")
    private String paymentProvider;

    @Value("${app.payment.mock.enabled:false}")
    private boolean mockPaymentEnabled;

    @Value("${springdoc.api-docs.enabled:false}")
    private boolean swaggerEnabled;

    @Value("${springdoc.swagger-ui.enabled:false}")
    private boolean swaggerUiEnabled;

    @Value("${app.cors.allowed-origins:}")
    private String allowedOrigins;

    @Value("${app.mail.frontend-base-url:}")
    private String frontendBaseUrl;

    @Value("${app.payment.callback-url:}")
    private String paymentCallbackUrl;

    @PostConstruct
    public void validate() {

        if ("MOCK".equalsIgnoreCase(paymentProvider.trim())
                || paymentProvider.isBlank()) {
            fail("Production payment provider is invalid");
        }

        if (mockPaymentEnabled) {
            fail("Mock payment must be disabled");
        }

        if (swaggerEnabled || swaggerUiEnabled) {
            fail("Swagger must be disabled");
        }

        validateJwtSecret();

        if (allowedOrigins.isBlank()
                || Arrays.stream(allowedOrigins.split(","))
                    .map(String::trim)
                    .anyMatch(origin ->
                        !origin.startsWith("https://")
                        || origin.contains("*")
                        || origin.contains("localhost"))) {

            fail("Production CORS origins are invalid");
        }

        if (!frontendBaseUrl.startsWith("https://")) {
            fail("Frontend URL must use HTTPS");
        }

        if (!paymentCallbackUrl.startsWith("https://")) {
            fail("Payment callback URL must use HTTPS");
        }
    }

    private void validateJwtSecret() {

        byte[] decoded;

        try {
            decoded = Base64.getDecoder().decode(jwtSecret);
        } catch (IllegalArgumentException e) {
            fail("JWT secret must be valid Base64");
            return;
        }

        if (decoded.length < 32) {
            fail("JWT secret must contain at least 256 bits");
        }
    }

    private void fail(String message) {
        throw new IllegalStateException(
            "PRODUCTION SECURITY ERROR: " + message
        );
    }
}