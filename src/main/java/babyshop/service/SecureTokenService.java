package babyshop.service;

import java.nio.charset.StandardCharsets;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

import java.util.Base64;
import java.util.HexFormat;

import org.springframework.stereotype.Service;

@Service
public class SecureTokenService {

    private static final SecureRandom RANDOM =
            new SecureRandom();

    public String generateToken() {

        byte[] bytes = new byte[32];

        RANDOM.nextBytes(bytes);

        return Base64.getUrlEncoder()
            .withoutPadding()
            .encodeToString(bytes);
    }

    public String hashToken(String token) {

        if (token == null
                || token.isBlank()
                || token.length() > 256) {

            throw new IllegalArgumentException(
                "Gecersiz token"
            );
        }

        try {

            MessageDigest digest =
                MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                token.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException exception) {

            throw new IllegalStateException(
                "SHA-256 kullanilamiyor",
                exception
            );
        }
    }
}