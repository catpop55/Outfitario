package com.outfitario.auth;

import com.outfitario.audit.AuditLog;
import com.outfitario.audit.AuditLogRepository;
import com.outfitario.common.DomainException;
import com.outfitario.integration.mail.MailSender;
import com.outfitario.user.User;
import com.outfitario.user.UserRepository;
import com.outfitario.user.UserStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * «He olvidado mi contraseña» (RF-05). La respuesta al pedir el enlace es siempre la misma, exista o no
 * la cuenta, para no revelar qué emails están registrados. El enlace caduca en 1 hora y solo sirve una vez.
 */
@Service
public class PasswordResetService {

    static final Duration VALIDITY = Duration.ofHours(1);

    /** Una cuenta pendiente de baja también puede recuperar el acceso (para poder cancelar la baja). */
    private static final Set<UserStatus> CAN_RESET = EnumSet.of(UserStatus.ACTIVE, UserStatus.PENDING_DELETION);

    private final UserRepository users;
    private final VerificationTokenService tokens;
    private final VerificationTokenRepository tokenRepository;
    private final RefreshTokenRepository refreshTokens;
    private final AuditLogRepository auditLogs;
    private final PasswordPolicy passwordPolicy;
    private final PasswordEncoder passwordEncoder;
    private final MailSender mail;
    private final Clock clock;
    private final String frontendUrl;

    public PasswordResetService(UserRepository users, VerificationTokenService tokens,
                                VerificationTokenRepository tokenRepository, RefreshTokenRepository refreshTokens,
                                AuditLogRepository auditLogs, PasswordPolicy passwordPolicy,
                                PasswordEncoder passwordEncoder, MailSender mail, Clock clock,
                                @Value("${outfitario.frontend-url}") String frontendUrl) {
        this.users = users;
        this.tokens = tokens;
        this.tokenRepository = tokenRepository;
        this.refreshTokens = refreshTokens;
        this.auditLogs = auditLogs;
        this.passwordPolicy = passwordPolicy;
        this.passwordEncoder = passwordEncoder;
        this.mail = mail;
        this.clock = clock;
        this.frontendUrl = frontendUrl;
    }

    @Transactional
    public void requestReset(String email) {
        users.findByEmailIgnoreCase(email.strip())
                .filter(u -> CAN_RESET.contains(u.getStatus()))
                .ifPresent(this::sendLink);
    }

    private void sendLink(User user) {
        Instant now = Instant.now(clock);
        // Solo vale el último enlace pedido: los anteriores dejan de funcionar
        // (se cambian las entidades, no con un UPDATE masivo, para que Hibernate no conserve copias desfasadas)
        tokenRepository.findByUserIdAndPurposeAndUsedAtIsNull(user.getId(), VerificationToken.Purpose.PASSWORD_RESET)
                .forEach(old -> old.setUsedAt(now));
        String token = tokens.create(user, VerificationToken.Purpose.PASSWORD_RESET, VALIDITY);
        auditLogs.save(new AuditLog(user.getId(), "PASSWORD_RESET_REQUESTED", Map.of(), now));
        mail.send(user.getEmail(), "Restablece tu contraseña de Outfitario",
                "Hola, " + user.getDisplayName() + ". Abre este enlace para elegir una contraseña nueva "
                        + "(caduca en 1 hora y solo sirve una vez):\n"
                        + frontendUrl + "/auth/restablecer?token=" + token + "\n\n"
                        + "Si no lo has pedido tú, ignora este mensaje: tu contraseña sigue siendo la misma.");
    }

    /** Guarda la contraseña nueva, quita el bloqueo por intentos fallidos y cierra todas las sesiones. */
    @Transactional
    public void reset(String rawToken, String newPassword) {
        VerificationToken token = tokens.consume(rawToken, VerificationToken.Purpose.PASSWORD_RESET);
        User user = token.getUser();
        if (!CAN_RESET.contains(user.getStatus())) {
            throw new DomainException("auth.invalidToken");
        }
        passwordPolicy.check(newPassword, user.getEmail(), user.getDisplayName());
        Instant now = Instant.now(clock);
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        refreshTokens.revokeAllForUser(user.getId(), now);
        auditLogs.save(new AuditLog(user.getId(), "PASSWORD_RESET", Map.of(), now));
    }
}
