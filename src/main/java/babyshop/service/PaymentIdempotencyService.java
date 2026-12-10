package babyshop.service;

import java.util.Optional;
import java.util.regex.Pattern;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import babyshop.entity.Payment;

import babyshop.exception.ApiException;

import babyshop.repository.PaymentRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PaymentIdempotencyService {

    private static final Pattern KEY_PATTERN =
            Pattern.compile("[A-Za-z0-9_-]{16,100}");

    private final PaymentRepository paymentRepository;

    public String validateKey(String key) {

        if (key == null
                || !KEY_PATTERN.matcher(key).matches()) {

            throw new ApiException(

                HttpStatus.BAD_REQUEST,

                "INVALID_IDEMPOTENCY_KEY",

                "Gecersiz idempotency anahtari"
            );
        }

        return key;
    }

    public Optional<Payment> findExistingPayment(

            Long orderId,

            String idempotencyKey

    ) {

        return paymentRepository
                .findByOrderIdAndIdempotencyKey(

                    orderId,

                    idempotencyKey
                );
    }
}