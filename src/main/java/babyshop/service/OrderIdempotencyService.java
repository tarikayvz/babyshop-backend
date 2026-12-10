package babyshop.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import babyshop.entity.Order;
import babyshop.dto.order.CreateOrderRequest;
import babyshop.exception.ApiException;
import babyshop.repository.OrderRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class OrderIdempotencyService {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final String HASH_VERSION = "v2:";

    private static final String KEY_PATTERN =
            "[A-Za-z0-9_-]{16,100}";

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    private final OrderRepository orderRepository;

    // ==========================================
    // VALIDATE KEY
    // ==========================================

    public String validateKey(String key) {

        if (key == null || !key.matches(KEY_PATTERN)) {

            throw new ApiException(

                HttpStatus.BAD_REQUEST,

                "INVALID_IDEMPOTENCY_KEY",

                "Gecerli bir Idempotency-Key zorunludur"
            );
        }

        return key;
    }

    // ==========================================
    // GENERATE REQUEST HASH
    // ==========================================

    public String generateRequestHash(
            CreateOrderRequest request
    ) {

        String normalizedNote =
                normalizeNote(request.customerNote());

        String payload =

                HASH_VERSION

                + encodeField(
                    request.shippingAddressId()
                )

                + encodeField(
                    request.billingAddressId()
                )

                + encodeField(
                    request.shippingMethodId()
                )

                + encodeField(
                    normalizedNote
                );

        return sha256(payload);
    }

    // ==========================================
    // FIND EXISTING ORDER
    // ==========================================

    public Optional<Order> findExistingOrder(

            Long userId,

            String key,

            String requestHash
    ) {

        Optional<Order> existingOrder =
                orderRepository

                    .findByUserIdAndIdempotencyKey(

                        userId,

                        key
                    );

        existingOrder.ifPresent(order -> {

            if (!order.getRequestHash()
                    .equals(requestHash)) {

                throw new ApiException(

                    HttpStatus.CONFLICT,

                    "IDEMPOTENCY_KEY_CONFLICT",

                    "Bu anahtar farkli bir istek icin kullanildi"
                );
            }
        });

        return existingOrder;
    }

    // ==========================================
    // NORMALIZE NOTE
    // ==========================================

    public String normalizeNote(String note) {

        if (note == null || note.isBlank()) {

            return null;
        }

        return note.trim();
    }

    // ==========================================
    // ENCODE FIELD
    // ==========================================

    private String encodeField(Object value) {

        if (value == null) {

            return "-1:";
        }

        String text = value.toString();

        return text.length() + ":" + text;
    }

    // ==========================================
    // SHA-256
    // ==========================================

    private String sha256(String payload) {

        try {

            MessageDigest digest =
                    MessageDigest.getInstance(
                        "SHA-256"
                    );

            byte[] hash = digest.digest(

                payload.getBytes(
                    StandardCharsets.UTF_8
                )
            );

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException exception) {

            throw new IllegalStateException(

                "SHA-256 algoritmasi bulunamadi",

                exception
            );
        }
    }
}