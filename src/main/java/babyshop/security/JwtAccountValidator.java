package babyshop.security;

import org.springframework.stereotype.Component;

import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

import babyshop.entity.User;
import babyshop.repository.UserRepository;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class JwtAccountValidator
        implements OAuth2TokenValidator<Jwt> {

    private final UserRepository userRepository;

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {

        Long userId;

        try {

            userId = Long.valueOf(jwt.getSubject());

        } catch (RuntimeException exception) {

            return invalidToken();
        }

        Object versionClaim =
                jwt.getClaims().get("token_version");

        if (!(versionClaim instanceof Number version)) {

            return invalidToken();
        }

        User user = userRepository
            .findById(userId)
            .orElse(null);

        if (user == null || !user.isActive()) {

            return invalidToken();
        }

        if (user.getTokenVersion()
                != version.longValue()) {

            return invalidToken();
        }

        if (!user.getRole().name().equals(
                jwt.getClaimAsString("role"))) {

            return invalidToken();
        }

        return OAuth2TokenValidatorResult.success();
    }

    private OAuth2TokenValidatorResult invalidToken() {

        return OAuth2TokenValidatorResult.failure(

            new OAuth2Error(

                "invalid_token",

                "Token gecersiz veya iptal edilmis",

                null
            )
        );
    }
}