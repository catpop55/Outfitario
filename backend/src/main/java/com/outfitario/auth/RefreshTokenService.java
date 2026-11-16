package com.outfitario.auth;

import com.outfitario.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

/**
 * Refresh tokens opacos con rotación: cada uso devuelve uno nuevo y revoca el anterior.
 * Si llega un token ya revocado, alguien lo ha copiado: se revoca toda su familia.
 */
@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    public static final Duration VALIDITY = Duration.ofDays(30);
    private static final SecureRandom RANDOM = new SecureRandom();

    public record Rotation(User user, String newRawToken) {}

    private final RefreshTokenRepository repository;
    private final Clock clock;

    @Transactional
    public String create(User user, String userAgent) {
        return save(user, UUID.randomUUID().toString(), userAgent).raw();
    }

    /** noRollbackFor: la revocación de la familia debe guardarse aunque se rechace la petición. */
    @Transactional(noRollbackFor = BadCredentialsException.class)
    public Rotation rotate(String rawToken, String userAgent) {
        Instant now = Instant.now(clock);
        RefreshToken current = repository.findByTokenHash(sha256(rawToken))
                .orElseThrow(() -> new BadCredentialsException("refresh.invalid"));
        if (current.getRevokedAt() != null) {
            repository.revokeFamily(current.getFamilyId(), now);   // reutilización detectada
            throw new BadCredentialsException("refresh.reused");
        }
        if (!current.isActive(now)) {
            throw new BadCredentialsException("refresh.expired");
        }
        Saved next = save(current.getUser(), current.getFamilyId(), userAgent);
        current.setRevokedAt(now);
        current.setReplacedById(next.entity().getId());
        return new Rotation(current.getUser(), next.raw());
    }

    @Transactional
    public void revoke(String rawToken) {
        repository.findByTokenHash(sha256(rawToken)).ifPresent(t -> t.setRevokedAt(Instant.now(clock)));
    }

    private record Saved(RefreshToken entity, String raw) {}

    private Saved save(User user, String familyId, String userAgent) {
        byte[] bytes = new byte[32];                                  // 256 bits aleatorios
        RANDOM.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant now = Instant.now(clock);
        RefreshToken token = new RefreshToken();
        token.setUser(user);
        token.setTokenHash(sha256(raw));
        token.setFamilyId(familyId);
        token.setCreatedAt(now);
        token.setExpiresAt(now.plus(VALIDITY));
        token.setUserAgent(userAgent == null ? null : userAgent.substring(0, Math.min(255, userAgent.length())));
        return new Saved(repository.save(token), raw);
    }

    public static String sha256(String value) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
