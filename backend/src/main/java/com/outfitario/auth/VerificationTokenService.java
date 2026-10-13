package com.outfitario.auth;

import com.outfitario.common.DomainException;
import com.outfitario.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

@Service
@RequiredArgsConstructor
public class VerificationTokenService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final VerificationTokenRepository repository;
    private final Clock clock;

    /** Crea un token aleatorio de 256 bits y devuelve el valor en claro (para el enlace del email). */
    @Transactional
    public String create(User user, VerificationToken.Purpose purpose, Duration validity) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant now = Instant.now(clock);
        VerificationToken token = new VerificationToken();
        token.setUser(user);
        token.setTokenHash(RefreshTokenService.sha256(raw));
        token.setPurpose(purpose);
        token.setCreatedAt(now);
        token.setExpiresAt(now.plus(validity));
        repository.save(token);
        return raw;
    }

    /** Valida y gasta el token: solo sirve una vez y antes de caducar. */
    @Transactional
    public VerificationToken consume(String raw, VerificationToken.Purpose purpose) {
        Instant now = Instant.now(clock);
        VerificationToken token = repository.findByTokenHashAndPurpose(RefreshTokenService.sha256(raw), purpose)
                .filter(t -> t.getUsedAt() == null && t.getExpiresAt().isAfter(now))
                .orElseThrow(() -> new DomainException("auth.invalidToken"));
        token.setUsedAt(now);
        return token;
    }
}
