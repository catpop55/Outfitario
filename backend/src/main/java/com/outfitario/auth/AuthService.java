package com.outfitario.auth;

import com.outfitario.audit.AuditLog;
import com.outfitario.audit.AuditLogRepository;
import com.outfitario.user.User;
import com.outfitario.user.UserRepository;
import com.outfitario.user.UserStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final Duration LOCK_TIME = Duration.ofMinutes(15);

    private final AuthenticationManager authenticationManager;
    private final UserRepository users;
    private final TokenService tokens;
    private final RefreshTokenService refreshTokens;
    private final AuditLogRepository auditLogs;
    private final Clock clock;

    /** El refresh token NO va en el cuerpo JSON: el controlador lo envía en una cookie HttpOnly. */
    public record LoginResult(String accessToken, long expiresInSeconds, String refreshToken) {}

    /** noRollbackFor: el contador de intentos fallidos se guarda aunque se lance la excepción. */
    @Transactional(noRollbackFor = AuthenticationException.class)
    public LoginResult login(String email, String password, String userAgent) {
        Instant now = Instant.now(clock);
        try {
            authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(email, password));
        } catch (BadCredentialsException ex) {
            users.findByEmailIgnoreCase(email).ifPresent(u -> registerFailure(u, now));
            throw ex;
        }
        User user = users.findByEmailIgnoreCase(email).orElseThrow();
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        user.setLastLoginAt(now);
        auditLogs.save(new AuditLog(user.getId(), "LOGIN_OK", Map.of("userAgent", shorten(userAgent)), now));
        return issue(user, refreshTokens.create(user, userAgent), now);
    }

    @Transactional(noRollbackFor = AuthenticationException.class)
    public LoginResult refresh(String rawRefreshToken, String userAgent) {
        RefreshTokenService.Rotation rotation = refreshTokens.rotate(rawRefreshToken, userAgent);
        User user = rotation.user();
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new DisabledException("user.inactive");
        }
        return issue(user, rotation.newRawToken(), Instant.now(clock));
    }

    private LoginResult issue(User user, String refreshToken, Instant now) {
        TokenService.AccessToken token = tokens.issue(user);
        return new LoginResult(token.value(), Duration.between(now, token.expiresAt()).toSeconds(), refreshToken);
    }

    private void registerFailure(User user, Instant now) {
        int attempts = user.getFailedLoginAttempts() + 1;
        boolean locked = attempts >= MAX_FAILED_ATTEMPTS;
        if (locked) {
            user.setLockedUntil(now.plus(LOCK_TIME));
            attempts = 0;
        }
        user.setFailedLoginAttempts(attempts);
        auditLogs.save(new AuditLog(user.getId(), "LOGIN_FAILED", Map.of("locked", locked), now));
    }

    private static String shorten(String userAgent) {
        if (userAgent == null) return "";
        return userAgent.length() > 200 ? userAgent.substring(0, 200) : userAgent;
    }
}
