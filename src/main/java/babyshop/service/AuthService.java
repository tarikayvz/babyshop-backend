package babyshop.service;

import java.util.Locale;
import java.time.Duration;
import java.nio.charset.StandardCharsets;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import babyshop.dto.auth.AuthResponse;
import babyshop.dto.auth.LoginRequest;
import babyshop.dto.auth.RegisterRequest;
import babyshop.dto.auth.UserResponse;

import babyshop.entity.User;

import babyshop.enums.UserRole;
import babyshop.enums.AccountTokenType;

import babyshop.exception.ApiException;
import babyshop.mapper.UserMapper;
import babyshop.repository.UserRepository;
import babyshop.security.JwtService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;

    private final PasswordEncoder passwordEncoder;

    private final JwtService jwtService;

    private final UserMapper userMapper;

    private final AccountTokenService accountTokenService;

    private final AccountMailService accountMailService;

    @Value("${app.jwt.expiration}")
    private long expiration;

    @Value("${app.mail.verification-expiration-hours:24}")
    private long verificationExpirationHours;

    // ==========================================
    // REGISTER
    // ==========================================

    @Transactional
    public AuthResponse register(
            RegisterRequest request) {

        String email =
                normalizeEmail(request.email());

        validatePassword(request.password());

        if (userRepository.existsByEmailIgnoreCase(email)) {

            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "EMAIL_ALREADY_EXISTS",
                    "Bu e-posta adresi zaten kullaniliyor."
            );
        }

        User user = new User();

        user.setFirstName(
            request.firstName().trim()
        );

        user.setLastName(
            request.lastName().trim()
        );

        user.setEmail(email);

        user.setPassword(
            passwordEncoder.encode(
                request.password()
            )
        );

        user.setPhone(
            request.phone() == null
                ? null
                : request.phone().trim()
        );

        user.setRole(UserRole.CUSTOMER);

        user.setActive(true);

        user.setEmailVerified(false);

        user.setTokenVersion(0L);

        User savedUser =
                userRepository.saveAndFlush(user);

        // E-posta dogrulama tokeni olustur

        String verificationToken =
                accountTokenService.createToken(

                    savedUser,

                    AccountTokenType.EMAIL_VERIFICATION,

                    Duration.ofHours(
                        verificationExpirationHours
                    )
                );

        // Transaction tamamlandiktan sonra mail gonderilir

        accountMailService.sendVerification(
            savedUser,
            verificationToken
        );

        return createAuthResponse(savedUser);
    }

    // ==========================================
    // LOGIN
    // ==========================================

    @Transactional(readOnly = true)
    public AuthResponse login(
            LoginRequest request) {

        String email =
                normalizeEmail(request.email());

        validatePassword(request.password());

        User user = userRepository
                .findByEmailIgnoreCase(email)
                .orElseThrow(
                    this::invalidCredentials
                );

        if (!passwordEncoder.matches(

                request.password(),

                user.getPassword())) {

            throw invalidCredentials();
        }

        if (!user.isActive()) {

            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    "ACCOUNT_DISABLED",
                    "Hesabiniz aktif degil."
            );
        }

        return createAuthResponse(user);
    }

    // ==========================================
    // CURRENT USER
    // ==========================================

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(Long userId) {

        User user = userRepository
                .findById(userId)
                .orElseThrow(() -> new ApiException(

                    HttpStatus.UNAUTHORIZED,

                    "USER_NOT_FOUND",

                    "Kullanici bulunamadi."
                ));

        if (!user.isActive()) {

            throw new ApiException(
                    HttpStatus.FORBIDDEN,
                    "ACCOUNT_DISABLED",
                    "Hesabiniz aktif degil."
            );
        }

        return userMapper.toResponse(user);
    }

    // ==========================================
    // CREATE AUTH RESPONSE
    // ==========================================

    private AuthResponse createAuthResponse(
            User user) {

        String token =
                jwtService.generateToken(user);

        return new AuthResponse(

                token,

                "Bearer",

                expiration / 1000,

                userMapper.toResponse(user)
        );
    }

    // ==========================================
    // HELPER METHODS
    // ==========================================

    private String normalizeEmail(String email) {

        return email.trim()
                .toLowerCase(Locale.ROOT);
    }

    private void validatePassword(String password) {

        if (password.getBytes(
                StandardCharsets.UTF_8
            ).length > 72) {

            throw new ApiException(

                HttpStatus.BAD_REQUEST,

                "PASSWORD_TOO_LONG",

                "Sifre 72 bayttan uzun olamaz."
            );
        }
    }

    private ApiException invalidCredentials() {

        return new ApiException(

                HttpStatus.UNAUTHORIZED,

                "INVALID_CREDENTIALS",

                "E-posta veya sifre hatali."
        );
    }
}