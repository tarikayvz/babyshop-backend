package babyshop.security;

import java.time.Instant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;

import babyshop.entity.User;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class JwtService {

    private final JwtEncoder jwtEncoder;

    @Value("${app.jwt.expiration}")
    private long expiration;

    @Value("${app.jwt.issuer}")
    private String issuer;

    public String generateToken(User user) {

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()

                .issuer(issuer)

                .issuedAt(now)

                .expiresAt(now.plusMillis(expiration))

                .subject(user.getId().toString())

                .claim(
                    "role",
                    user.getRole().name()
                )

                .claim(
                    "token_version",
                    user.getTokenVersion()
                )

                .build();

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .build();

        return jwtEncoder.encode(

                JwtEncoderParameters.from(
                    header,
                    claims
                )

        ).getTokenValue();
    }
}