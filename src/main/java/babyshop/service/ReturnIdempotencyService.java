package babyshop.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import babyshop.dto.returns.CreateReturnRequest;
import babyshop.dto.returns.ReturnItemRequest;

import babyshop.entity.ReturnRequest;
import babyshop.exception.ApiException;
import babyshop.repository.ReturnRequestRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReturnIdempotencyService {

    private final ReturnRequestRepository returnRepository;

    public String validateKey(String key) {

        if (key == null
                || !key.matches("^[A-Za-z0-9_-]{16,100}$")) {

            throw new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "INVALID_IDEMPOTENCY_KEY",
                    "Gecersiz idempotency anahtari"
            );
        }

        return key;
    }

    public String generateRequestHash(
            CreateReturnRequest request) {

        StringBuilder data = new StringBuilder("v1:");

        data.append(encodeField(request.orderId()));
        data.append(encodeField(request.returnType()));
        data.append(encodeField(request.reason()));

        data.append(encodeField(
                normalizeNote(request.customerNote())
        ));

        data.append(encodeField(request.items().size()));

        request.items().stream()

                .sorted(Comparator.comparing(
                        ReturnItemRequest::orderItemId
                ))

                .forEach(item -> {

                    data.append(encodeField(
                            item.orderItemId()
                    ));

                    data.append(encodeField(
                            item.quantity()
                    ));

                    data.append(encodeField(
                            item.reason()
                    ));

                    data.append(encodeField(
                            normalizeNote(item.customerNote())
                    ));
                });

        return sha256(data.toString());
    }

    public Optional<ReturnRequest> findExistingReturn(

            Long userId,
            String key,
            String requestHash) {

        Optional<ReturnRequest> existing =
                returnRepository
                    .findByUserIdAndIdempotencyKey(
                            userId,
                            key
                    );

        existing.ifPresent(request -> {

            if (!request.getRequestHash()
                    .equals(requestHash)) {

                throw new ApiException(
                        HttpStatus.CONFLICT,
                        "IDEMPOTENCY_KEY_CONFLICT",
                        "Bu anahtar farkli bir iade talebinde kullanildi"
                );
            }
        });

        return existing;
    }

    public String normalizeNote(String note) {

        if (note == null || note.isBlank()) {

            return null;
        }

        return note.trim();
    }

    private String encodeField(Object value) {

        if (value == null) {

            return "-1:";
        }

        String text = value.toString();

        return text.length() + ":" + text;
    }

    private String sha256(String value) {

        try {

            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    value.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException exception) {

            throw new IllegalStateException(
                    "SHA-256 unavailable",
                    exception
            );
        }
    }
}