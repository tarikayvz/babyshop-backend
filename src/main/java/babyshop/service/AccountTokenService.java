package babyshop.service;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import babyshop.entity.AccountToken;
import babyshop.entity.User;
import babyshop.enums.AccountTokenType;
import babyshop.exception.ApiException;
import babyshop.repository.AccountTokenRepository;
import babyshop.repository.UserRepository;

import lombok.RequiredArgsConstructor;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

@Service
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class AccountTokenService {

    private final AccountTokenRepository tokenRepository;

    private final SecureTokenService secureTokenService;

    private final UserRepository userRepository;

    private final EntityManager entityManager;

    @Value("${app.mail.resend-cooldown-seconds:60}")
    private long cooldownSeconds;

    // ==========================================
    // CREATE TOKEN
    // ==========================================

    public String createToken(
            User user,
            AccountTokenType type,
            Duration expiration) {

        User lockedUser = userRepository
            .findByIdForUpdate(user.getId())
            .orElseThrow(this::invalidToken);

        Instant now = Instant.now()
            .truncatedTo(ChronoUnit.MICROS);

        tokenRepository
            .findFirstByUserIdAndTokenTypeOrderByCreatedAtDescIdDesc(
                lockedUser.getId(),
                type
            )
            .ifPresent(previous -> {

                if (previous.getCreatedAt()
                        .plusSeconds(cooldownSeconds)
                        .isAfter(now)) {

                    throw new ApiException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "TOKEN_COOLDOWN",
                        "Yeni istek icin biraz bekleyiniz"
                    );
                }
            });

        tokenRepository.revokeUnusedTokens(
            lockedUser.getId(),
            type,
            now
        );

        String rawToken =
                secureTokenService.generateToken();

        AccountToken token = new AccountToken();

        token.setUser(lockedUser);
        token.setTokenType(type);

        token.setTokenHash(
            secureTokenService.hashToken(rawToken)
        );

        token.setCreatedAt(now);
        token.setExpiresAt(now.plus(expiration));

        tokenRepository.saveAndFlush(token);

        return rawToken;
    }

    // ==========================================
    // CONSUME TOKEN
    // ==========================================

    public User consumeToken(
            String rawToken,
            AccountTokenType expectedType) {

        if (rawToken == null
                || !rawToken.matches("[A-Za-z0-9_-]{43}")) {

            throw invalidToken();
        }

        String hash =
                secureTokenService.hashToken(rawToken);

        AccountToken existing = tokenRepository
            .findByTokenHash(hash)
            .orElseThrow(this::invalidToken);

        // Once kullanici, sonra token kilitlenir.

        User user = userRepository
            .findByIdForUpdate(
                existing.getUser().getId()
            )
            .orElseThrow(this::invalidToken);

        AccountToken token = tokenRepository
            .findByTokenHashForUpdate(hash)
            .orElseThrow(this::invalidToken);

        entityManager.refresh(
        	    token,
        	    LockModeType.PESSIMISTIC_WRITE
        	);

        	entityManager.refresh(
        	    user,
        	    LockModeType.PESSIMISTIC_WRITE
        	);
        return consumeLockedToken(
            user,
            token,
            expectedType
        );
    }

    private User consumeLockedToken(
            User user,
            AccountToken token,
            AccountTokenType expectedType) {

        if (!user.isActive()
                || token.getTokenType() != expectedType
                || !token.isValid()) {

            throw invalidToken();
        }

        token.setUsedAt(
            Instant.now().truncatedTo(ChronoUnit.MICROS)
        );

        tokenRepository.saveAndFlush(token);

        return user;
    }

    // ==========================================
    // REVOKE TOKENS
    // ==========================================

    public void revokeTokens(
            Long userId,
            AccountTokenType type) {

        userRepository.findByIdForUpdate(userId)
            .orElseThrow(this::invalidToken);

        tokenRepository.revokeUnusedTokens(
            userId,
            type,
            Instant.now()
                .truncatedTo(ChronoUnit.MICROS)
        );
    }

    private ApiException invalidToken() {

        return new ApiException(
            HttpStatus.BAD_REQUEST,
            "INVALID_ACCOUNT_TOKEN",
            "Baglanti gecersiz veya kullanim suresi dolmus"
        );
    }
}