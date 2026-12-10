package babyshop.service;

import java.nio.charset.StandardCharsets;
import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.account.AccountActionResponse;
import babyshop.dto.account.ChangePasswordRequest;
import babyshop.dto.account.ResetPasswordRequest;

import babyshop.entity.User;
import babyshop.enums.AccountTokenType;
import babyshop.exception.ApiException;
import babyshop.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PasswordService {

    private final UserRepository userRepository;

    private final AccountTokenService tokenService;

    private final AccountMailService accountMailService;

    private final PasswordEncoder passwordEncoder;

    @Value("${app.mail.reset-expiration-minutes:15}")
    private long expirationMinutes;

    // ==========================================
    // FORGOT PASSWORD
    // ==========================================

    @Transactional
    public AccountActionResponse forgotPassword(
            String email) {

        User user = userRepository
            .findByEmailIgnoreCase(email.trim())
            .orElse(null);

        if (user != null) {

            user = userRepository
                .findByIdForUpdate(user.getId())
                .orElse(null);
        }

        if (user != null && user.isActive()) {

            try {

                String token = tokenService.createToken(
                    user,
                    AccountTokenType.PASSWORD_RESET,
                    Duration.ofMinutes(expirationMinutes)
                );

                accountMailService.sendPasswordReset(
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
            "Hesap uygunsa sifre sifirlama e-postasi gonderilecektir"
        );
    }

    // ==========================================
    // RESET PASSWORD
    // ==========================================

    @Transactional
    public AccountActionResponse resetPassword(
            ResetPasswordRequest request) {

        validatePassword(request.newPassword());

        User user = tokenService.consumeToken(
            request.token(),
            AccountTokenType.PASSWORD_RESET
        );

        updatePassword(
            user,
            request.newPassword()
        );

        return new AccountActionResponse(
            "Sifreniz basariyla sifirlandi"
        );
    }

    // ==========================================
    // CHANGE PASSWORD
    // ==========================================

    @Transactional
    public AccountActionResponse changePassword(
            Long userId,
            ChangePasswordRequest request) {

        validatePassword(request.newPassword());

        User user = userRepository
            .findByIdForUpdate(userId)
            .orElseThrow(() -> new ApiException(
                HttpStatus.NOT_FOUND,
                "USER_NOT_FOUND",
                "Kullanici bulunamadi"
            ));

        if (!user.isActive()) {

            throw new ApiException(
                HttpStatus.FORBIDDEN,
                "ACCOUNT_INACTIVE",
                "Hesap aktif degil"
            );
        }

        if (!passwordEncoder.matches(
                request.currentPassword(),
                user.getPassword())) {

            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "INVALID_CURRENT_PASSWORD",
                "Mevcut sifreniz hatali"
            );
        }

        updatePassword(
            user,
            request.newPassword()
        );

        return new AccountActionResponse(
            "Sifreniz basariyla degistirildi"
        );
    }

    // ==========================================
    // UPDATE PASSWORD
    // ==========================================

    private void updatePassword(
            User user,
            String newPassword) {

        if (passwordEncoder.matches(
                newPassword,
                user.getPassword())) {

            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "SAME_PASSWORD",
                "Yeni sifre eski sifreden farkli olmalidir"
            );
        }

        user.setPassword(
            passwordEncoder.encode(newPassword)
        );

        // Eski JWT tokenlarini gecersiz kil

        user.incrementTokenVersion();

        userRepository.saveAndFlush(user);

        tokenService.revokeTokens(
            user.getId(),
            AccountTokenType.PASSWORD_RESET
        );

        accountMailService.sendPasswordChanged(user);
    }

    private void validatePassword(String password) {

        if (password == null
                || password.isBlank()
                || password.length() < 8
                || password.getBytes(
                    StandardCharsets.UTF_8
                ).length > 72) {

            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "INVALID_PASSWORD",
                "Sifre en az 8 karakter ve en fazla 72 byte olmalidir"
            );
        }
    }
}