package com.outfitario.privacy;

import com.outfitario.auth.RefreshTokenService;
import com.outfitario.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;

/**
 * Registro de las solicitudes de derechos RGPD (tabla gdpr_requests). Sirve para acreditar que se
 * atendieron y en plazo (1 mes, art. 12.3). Guarda el hash del email, no el email: tras una supresión
 * no debe quedar ningún dato personal, pero sí poder demostrar que se cumplió.
 */
@Component
@RequiredArgsConstructor
class GdprRequests {

    enum Type { ACCESS, PORTABILITY, ERASURE }

    static final Duration LEGAL_DEADLINE = Duration.ofDays(30);

    private final JdbcTemplate jdbc;

    /** Solicitud que queda abierta (p. ej. una baja, que se completa pasados 14 días). */
    void open(User user, Type type, Instant now) {
        jdbc.update("""
                        INSERT INTO gdpr_requests (user_id, email_hash, request_type, status, requested_at, due_at)
                        VALUES (?, ?, ?, 'RECEIVED', ?, ?)""",
                user.getId(), emailHash(user), type.name(), Timestamp.from(now), Timestamp.from(now.plus(LEGAL_DEADLINE)));
    }

    /** Solicitud que se atiende en el momento (p. ej. una exportación). */
    void completed(User user, Type type, Instant now) {
        jdbc.update("""
                        INSERT INTO gdpr_requests (user_id, email_hash, request_type, status, requested_at, due_at, completed_at)
                        VALUES (?, ?, ?, 'COMPLETED', ?, ?, ?)""",
                user.getId(), emailHash(user), type.name(), Timestamp.from(now),
                Timestamp.from(now.plus(LEGAL_DEADLINE)), Timestamp.from(now));
    }

    void close(Long userId, Type type, String notes, Instant now) {
        jdbc.update("""
                        UPDATE gdpr_requests SET status = 'COMPLETED', completed_at = ?, notes = ?
                        WHERE user_id = ? AND request_type = ? AND status IN ('RECEIVED', 'IN_PROGRESS')""",
                Timestamp.from(now), notes, userId, type.name());
    }

    private static String emailHash(User user) {
        return RefreshTokenService.sha256(user.getEmail().toLowerCase(Locale.ROOT));
    }
}
