package com.outfitario.legal;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

/** Versión publicada de un texto legal. Los consentimientos apuntan a la versión exacta que se aceptó. */
@Entity
@Table(name = "legal_documents")
@Getter
@NoArgsConstructor
public class LegalDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "doc_type", nullable = false, length = 30)
    private String docType;

    @Column(nullable = false, length = 20)
    private String version;

    @Column(nullable = false, length = 10)
    private String locale;

    @Column(nullable = false, length = 500)
    private String url;

    @Column(name = "published_at", nullable = false)
    private Instant publishedAt;

    @Column(name = "is_current", nullable = false)
    private boolean current;
}
