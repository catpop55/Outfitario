package com.outfitario.outfit;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;

/**
 * Valoración de un outfit. Guarda una copia de sus rasgos: si el outfit se borra, el aprendizaje se conserva
 * y el modelo de gustos se puede recalcular si cambia el algoritmo.
 */
@Entity
@Table(name = "outfit_feedback")
@Getter
@NoArgsConstructor
public class OutfitFeedback {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "outfit_id")
    private Long outfitId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "feedback_type", nullable = false, length = 20)
    private FeedbackType type;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(length = 30)
    private FeedbackReason reason;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private Map<String, Object> features;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public OutfitFeedback(Long userId, Long outfitId, FeedbackType type, FeedbackReason reason,
                          Map<String, Object> features, Instant now) {
        this.userId = userId;
        this.outfitId = outfitId;
        this.type = type;
        this.reason = reason;
        this.features = features;
        this.createdAt = now;
    }
}
