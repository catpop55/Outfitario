package com.outfitario.shop;

import com.outfitario.user.User;
import com.outfitario.wardrobe.Garment;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/** Análisis de una prenda vista en una tienda. Si no se compra, se borra sola a los 30 días (RN-10). */
@Entity
@Table(name = "shop_scans")
@Getter
@Setter
@NoArgsConstructor
public class ShopScan {

    public enum Verdict { RECOMMENDED, CONSIDER, NOT_RECOMMENDED }

    public enum Decision { UNDECIDED, BOUGHT, DISCARDED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "public_id", nullable = false, unique = true, length = 36, updatable = false)
    private String publicId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, updatable = false)
    private User user;

    /** La prenda fotografiada, guardada como CANDIDATE (invisible en el armario hasta que se compra). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "candidate_garment_id")
    private Garment candidate;

    @Column(name = "store_name", length = 100)
    private String storeName;

    @Column(precision = 10, scale = 2)
    private BigDecimal price;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(nullable = false, length = 3)
    private String currency = "EUR";

    @Column(name = "compatibility_score", precision = 5, scale = 2)
    private BigDecimal compatibilityScore;

    @Column(name = "new_outfits_count", nullable = false)
    private int newOutfitsCount;

    @Column(name = "similar_garments_count", nullable = false)
    private int similarGarmentsCount;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(length = 20)
    private Verdict verdict;

    /** Detalle del cálculo: motivos a favor y en contra, prendas parecidas y mejores outfits. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "analysis")
    private Map<String, Object> analysis;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private Decision decision = Decision.UNDECIDED;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @PrePersist
    void prePersist() {
        if (publicId == null) {
            publicId = UUID.randomUUID().toString();
        }
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }
}
