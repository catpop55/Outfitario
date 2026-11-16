package com.outfitario.audit;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;

@Entity
@Table(name = "audit_logs")
@Getter
@NoArgsConstructor
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "actor_type", nullable = false, length = 10)
    private String actorType = "USER";

    @Column(nullable = false, length = 60)
    private String action;

    /** Columna JSON de MySQL mapeada a un Map (Hibernate la serializa con Jackson). */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "metadata")
    private Map<String, Object> metadata;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public AuditLog(Long userId, String action, Map<String, Object> metadata, Instant now) {
        this.userId = userId;
        this.action = action;
        this.metadata = metadata;
        this.createdAt = now;
    }

    /** Acción hecha por una tarea automática (p. ej. el borrado definitivo de una cuenta). */
    public static AuditLog system(String action, Map<String, Object> metadata, Instant now) {
        AuditLog log = new AuditLog(null, action, metadata, now);
        log.actorType = "SYSTEM";
        return log;
    }
}
