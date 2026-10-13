package com.outfitario.outfit;

import com.outfitario.catalog.Occasion;
import com.outfitario.catalog.Slot;
import com.outfitario.user.User;
import com.outfitario.wardrobe.Garment;
import com.outfitario.wardrobe.Season;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Conjunto de prendas, sugerido por el motor o creado a mano, con su puntuación y sus motivos. */
@Entity
@Table(name = "outfits")
@Getter
@Setter
@NoArgsConstructor
public class Outfit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "public_id", nullable = false, unique = true, length = 36, updatable = false)
    private String publicId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, updatable = false)
    private User user;

    @Column(length = 80)
    private String name;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private OutfitSource source = OutfitSource.GENERATED;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private OutfitStatus status = OutfitStatus.SUGGESTED;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "occasion_id")
    private Occasion occasion;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(length = 10)
    private Season season;

    @Column(name = "target_temp_c", precision = 4, scale = 1)
    private BigDecimal targetTempC;

    @Column(precision = 5, scale = 2)
    private BigDecimal score;

    /** Puntuación de cada criterio (color, gustos, formalidad...) para explicar la nota. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "score_breakdown")
    private Map<String, Object> scoreBreakdown;

    /** Motivos de la recomendación como claves i18n con parámetros (p. ej. color.analogous:NAVY+LIGHT_BLUE). */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "explanation")
    private List<String> explanation;

    @Column(name = "algorithm_version", length = 20)
    private String algorithmVersion;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "combination_hash", nullable = false, length = 64)
    private String combinationHash;

    @Column(name = "shop_scan_id")
    private Long shopScanId;

    @Column(name = "is_favorite", nullable = false)
    private boolean favorite;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "outfit", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("layerOrder")
    private List<OutfitItem> items = new ArrayList<>();

    @PrePersist
    void prePersist() {
        if (publicId == null) {
            publicId = UUID.randomUUID().toString();
        }
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public void addItem(Garment garment, Slot slot, int layerOrder) {
        OutfitItem item = new OutfitItem();
        item.setOutfit(this);
        item.setGarment(garment);
        item.setSlot(slot);
        item.setLayerOrder(layerOrder);
        items.add(item);
    }
}
