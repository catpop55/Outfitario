package com.outfitario.user;

import com.outfitario.audit.AuditLog;
import com.outfitario.audit.AuditLogRepository;
import com.outfitario.auth.PasswordPolicy;
import com.outfitario.auth.RefreshTokenRepository;
import com.outfitario.common.DomainException;
import com.outfitario.common.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Cuenta del usuario que ha iniciado sesión: datos, estadísticas, consentimientos y contraseña. */
@Service
@RequiredArgsConstructor
public class MeService {

    /** Consentimientos que el usuario puede dar o retirar desde el perfil (términos y privacidad no: son la base del servicio). */
    public static final Set<ConsentType> EDITABLE_CONSENTS =
            EnumSet.of(ConsentType.AI_GARMENT_ANALYSIS, ConsentType.PERSONALIZATION, ConsentType.MARKETING_EMAIL);

    public record Stats(long garments, long favorites, long drafts, long timesWorn, long savedOutfits) {}

    /** deletionScheduledAt solo tiene valor si la cuenta está pendiente de baja: es cuándo se borrará todo. */
    public record MeResponse(String id, String email, String displayName, LocalDate birthDate,
                             FashionPreference fashionPreference, List<String> roles, boolean emailVerified,
                             Instant createdAt, UserStatus status, Instant deletionScheduledAt,
                             Stats stats, Map<ConsentType, Boolean> consents) {}

    /** Plazo para cancelar una baja (RN-12). Lo aplica AccountDeletionService; aquí solo se informa. */
    public static final java.time.Duration DELETION_GRACE_PERIOD = java.time.Duration.ofDays(14);

    private final UserRepository users;
    private final UserConsentRepository consents;
    private final RefreshTokenRepository refreshTokens;
    private final AuditLogRepository auditLogs;
    private final PasswordEncoder passwordEncoder;
    private final PasswordPolicy passwordPolicy;
    private final JdbcTemplate jdbc;
    private final Clock clock;

    @Transactional(readOnly = true)
    public MeResponse me(String userPublicId) {
        User u = find(userPublicId);
        Map<ConsentType, Boolean> current = new LinkedHashMap<>();
        for (ConsentType type : EDITABLE_CONSENTS) {
            current.put(type, consents.isGranted(u.getId(), type));
        }
        return new MeResponse(u.getPublicId(), u.getEmail(), u.getDisplayName(), u.getBirthDate(),
                u.getFashionPreference(), u.getRoles().stream().map(Role::getName).sorted().toList(),
                u.getEmailVerifiedAt() != null, u.getCreatedAt(), u.getStatus(),
                u.getStatus() == UserStatus.PENDING_DELETION && u.getDeletedAt() != null
                        ? u.getDeletedAt().plus(DELETION_GRACE_PERIOD) : null,
                stats(u.getId()), current);
    }

    @Transactional
    public MeResponse update(String userPublicId, String displayName, FashionPreference fashionPreference) {
        User u = find(userPublicId);
        if (displayName != null) {
            if (displayName.isBlank()) {
                throw new DomainException("profile.nameRequired");
            }
            u.setDisplayName(displayName.strip());
        }
        if (fashionPreference != null) {
            u.setFashionPreference(fashionPreference);
        }
        return me(userPublicId);
    }

    /** Dar o retirar un consentimiento: se añade una fila nueva (el historial nunca se modifica). */
    @Transactional
    public MeResponse setConsent(String userPublicId, ConsentType type, boolean granted, String userAgent) {
        if (!EDITABLE_CONSENTS.contains(type)) {
            throw new DomainException("consent.notEditable");
        }
        User u = find(userPublicId);
        Instant now = Instant.now(clock);
        consents.save(new UserConsent(u.getId(), type, granted, null, userAgent, now));
        auditLogs.save(new AuditLog(u.getId(), "CONSENT_CHANGED", Map.of("type", type.name(), "granted", granted), now));
        return me(userPublicId);
    }

    /** Cambia la contraseña (pide la actual) y cierra todas las sesiones abiertas en otros dispositivos. */
    @Transactional
    public void changePassword(String userPublicId, String currentPassword, String newPassword) {
        User u = find(userPublicId);
        if (u.getPasswordHash() == null || !passwordEncoder.matches(currentPassword, u.getPasswordHash())) {
            throw new DomainException("auth.wrongPassword");
        }
        passwordPolicy.check(newPassword, u.getEmail(), u.getDisplayName());
        Instant now = Instant.now(clock);
        u.setPasswordHash(passwordEncoder.encode(newPassword));
        refreshTokens.revokeAllForUser(u.getId(), now);
        auditLogs.save(new AuditLog(u.getId(), "PASSWORD_CHANGED", Map.of(), now));
    }

    private Stats stats(Long userId) {
        return jdbc.queryForObject("""
                        SELECT COALESCE(SUM(status IN ('ACTIVE','IN_LAUNDRY')), 0)                  AS garments,
                               COALESCE(SUM(status IN ('ACTIVE','IN_LAUNDRY') AND is_favorite), 0)  AS favorites,
                               COALESCE(SUM(status = 'DRAFT'), 0)                                   AS drafts,
                               COALESCE(SUM(times_worn), 0)                                         AS worn,
                               (SELECT COUNT(*) FROM outfits o WHERE o.user_id = ? AND o.status = 'SAVED') AS outfits
                        FROM garments WHERE user_id = ?
                        """,
                (rs, i) -> new Stats(rs.getLong("garments"), rs.getLong("favorites"), rs.getLong("drafts"),
                        rs.getLong("worn"), rs.getLong("outfits")),
                userId, userId);
    }

    private User find(String userPublicId) {
        return users.findByPublicId(userPublicId).orElseThrow(() -> new NotFoundException("user.notFound"));
    }
}
