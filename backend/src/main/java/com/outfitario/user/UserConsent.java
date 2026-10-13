package com.outfitario.user;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

/**
 * Historial de consentimientos: solo se insertan filas, nunca se modifican.
 * El estado actual de un consentimiento es la fila más reciente de su tipo (prueba ante la AEPD).
 */
@Entity
@Table(name = "user_consents")
@Getter
@NoArgsConstructor
public class UserConsent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "consent_type", nullable = false, length = 40)
    private ConsentType consentType;

    @Column(nullable = false)
    private boolean granted;

    @Column(name = "legal_document_id")
    private Long legalDocumentId;

    @Column(nullable = false, length = 20)
    private String source = "WEB";

    @Column(name = "user_agent")
    private String userAgent;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public UserConsent(Long userId, ConsentType type, boolean granted, Long legalDocumentId, String userAgent, Instant now) {
        this.userId = userId;
        this.consentType = type;
        this.granted = granted;
        this.legalDocumentId = legalDocumentId;
        this.userAgent = userAgent == null ? null : userAgent.substring(0, Math.min(255, userAgent.length()));
        this.createdAt = now;
    }
}
