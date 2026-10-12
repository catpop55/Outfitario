package com.outfitario.auth;

import com.outfitario.user.Role;
import com.outfitario.user.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
public class TokenService {

    public record AccessToken(String value, Instant expiresAt) {}

    private final JwtEncoder encoder;
    private final Clock clock;
    private final long accessTokenMinutes;

    public TokenService(JwtEncoder encoder, Clock clock,
                        @Value("${outfitario.security.access-token-minutes}") long accessTokenMinutes) {
        this.encoder = encoder;
        this.clock = clock;
        this.accessTokenMinutes = accessTokenMinutes;
    }

    /** Access token de vida corta. El "sub" es el UUID público, nunca el id interno ni el email. */
    public AccessToken issue(User user) {
        Instant now = Instant.now(clock);
        Instant expiresAt = now.plus(accessTokenMinutes, ChronoUnit.MINUTES);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("outfitario")
                .issuedAt(now)
                .expiresAt(expiresAt)
                .subject(user.getPublicId())
                .claim("roles", user.getRoles().stream().map(Role::getName).toList())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String value = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new AccessToken(value, expiresAt);
    }
}
