package com.outfitario.privacy;

import com.outfitario.audit.AuditLog;
import com.outfitario.audit.AuditLogRepository;
import com.outfitario.auth.RefreshTokenRepository;
import com.outfitario.common.DomainException;
import com.outfitario.common.NotFoundException;
import com.outfitario.config.TimeConfig;
import com.outfitario.integration.mail.MailSender;
import com.outfitario.integration.storage.StorageService;
import com.outfitario.user.MeService;
import com.outfitario.user.User;
import com.outfitario.user.UserRepository;
import com.outfitario.user.UserStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * Baja de la cuenta (CU-04, RF-09, RF-47, RN-12).
 *  1. El usuario la pide confirmando su contraseña: la cuenta pasa a PENDING_DELETION y se cierran sus sesiones.
 *  2. Durante 14 días puede entrar y cancelarla.
 *  3. Pasado el plazo, la tarea nocturna borra sus fotos y todas sus filas (las tablas hijas caen en cascada).
 *     Solo queda el hash del email en gdpr_requests, como prueba de que la solicitud se atendió.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AccountDeletionService {

    public static final Duration GRACE_PERIOD = MeService.DELETION_GRACE_PERIOD;

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(TimeConfig.USER_ZONE);

    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final AuditLogRepository auditLogs;
    private final GdprRequests gdprRequests;
    private final PasswordEncoder passwordEncoder;
    private final StorageService storage;
    private final MailSender mail;
    private final JdbcTemplate jdbc;
    private final Clock clock;

    /** Devuelve la fecha a partir de la cual se borrará todo. */
    @Transactional
    public Instant requestDeletion(String userPublicId, String password) {
        User u = find(userPublicId);
        if (u.getStatus() == UserStatus.PENDING_DELETION) {
            throw new DomainException("account.alreadyPendingDeletion");
        }
        if (u.getPasswordHash() == null || !passwordEncoder.matches(password, u.getPasswordHash())) {
            throw new DomainException("auth.wrongPassword");
        }
        Instant now = Instant.now(clock);
        Instant deletionDate = now.plus(GRACE_PERIOD);
        u.setStatus(UserStatus.PENDING_DELETION);
        u.setDeletedAt(now);
        refreshTokens.revokeAllForUser(u.getId(), now);
        gdprRequests.open(u, GdprRequests.Type.ERASURE, now);
        auditLogs.save(new AuditLog(u.getId(), "DELETION_REQUESTED", Map.of(), now));
        mail.send(u.getEmail(), "Hemos recibido tu solicitud de baja",
                "Hola, " + u.getDisplayName() + ". Tu cuenta de Outfitario y todas tus fotos se borrarán el "
                        + DATE.format(deletionDate) + ".\n"
                        + "Si cambias de idea, inicia sesión antes de esa fecha y pulsa «Cancelar la baja».");
        return deletionDate;
    }

    @Transactional
    public void cancelDeletion(String userPublicId) {
        User u = find(userPublicId);
        if (u.getStatus() != UserStatus.PENDING_DELETION) {
            throw new DomainException("account.notPendingDeletion");
        }
        Instant now = Instant.now(clock);
        u.setStatus(UserStatus.ACTIVE);
        u.setDeletedAt(null);
        gdprRequests.close(u.getId(), GdprRequests.Type.ERASURE, "Cancelada por el usuario dentro del plazo", now);
        auditLogs.save(new AuditLog(u.getId(), "DELETION_CANCELLED", Map.of(), now));
    }

    /** Ids de las cuentas cuyo plazo de cancelación ya ha pasado. */
    @Transactional(readOnly = true)
    public List<Long> dueForPurge(Instant now) {
        return jdbc.queryForList("SELECT id FROM users WHERE status = 'PENDING_DELETION' AND deleted_at <= ?",
                Long.class, java.sql.Timestamp.from(now.minus(GRACE_PERIOD)));
    }

    /**
     * Borrado definitivo de una cuenta (cada una en su propia transacción: si una falla, las demás siguen).
     * Las fotos se borran después de confirmar la transacción, para no perderlas si el borrado de la BD falla.
     */
    @Transactional
    public void purge(Long userId) {
        User u = users.findById(userId).orElse(null);
        if (u == null || u.getStatus() != UserStatus.PENDING_DELETION) {
            return;   // ya borrada, o la baja se canceló mientras tanto
        }
        Instant now = Instant.now(clock);
        String folder = "users/" + u.getPublicId();
        gdprRequests.close(userId, GdprRequests.Type.ERASURE, "Cuenta, datos y fotos borrados", now);
        users.delete(u);   // el resto de tablas del usuario caen solas: ON DELETE CASCADE en la BD
        users.flush();
        auditLogs.save(AuditLog.system("ACCOUNT_PURGED", Map.of(), now));
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                storage.deletePrefix(folder);
            }
        });
    }

    private User find(String userPublicId) {
        return users.findByPublicId(userPublicId).orElseThrow(() -> new NotFoundException("user.notFound"));
    }
}
