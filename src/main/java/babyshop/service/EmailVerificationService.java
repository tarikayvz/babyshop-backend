package babyshop.service;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.account.AccountActionResponse;
import babyshop.entity.User;
import babyshop.enums.AccountTokenType;
import babyshop.exception.ApiException;
import babyshop.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EmailVerificationService {

    private final UserRepository userRepository;

    private final AccountTokenService tokenService;

    private final AccountMailService accountMailService;

    @Value("${app.mail.verification-expiration-hours:24}")
    private long expirationHours;

    // ==========================================
    // SEND VERIFICATION
    // ==========================================

    @Transactional
    public AccountActionResponse sendVerification(
            String email) {

        User user = userRepository
            .findByEmailIgnoreCase(email.trim())
            .orElse(null);

        if (user != null) {

            user = userRepository
                .findByIdForUpdate(user.getId())
                .orElse(null);
        }

        if (user != null
                && user.isActive()
                && !user.isEmailVerified()) {

            try {

                String token = tokenService.createToken(
                    user,
                    AccountTokenType.EMAIL_VERIFICATION,
                    Duration.ofHours(expirationHours)
                );

                accountMailService.sendVerification(
                    user,
                    token
                );

            } catch (ApiException exception) {

                if (!"TOKEN_COOLDOWN".equals(
                        exception.getCode())) {

                    throw exception;
                }
            }
        }

        return new AccountActionResponse(
            "Hesap uygunsa dogrulama e-postasi gonderilecektir"
        );
    }

    // ==========================================
    // VERIFY EMAIL
    // ==========================================

    @Transactional
    public AccountActionResponse verifyEmail(
            String token) {

        User user = tokenService.consumeToken(
            token,
            AccountTokenType.EMAIL_VERIFICATION
        );

        user.setEmailVerified(true);

        userRepository.save(user);

        return new AccountActionResponse(
            "E-posta adresiniz dogrulandi"
        );
    }
}