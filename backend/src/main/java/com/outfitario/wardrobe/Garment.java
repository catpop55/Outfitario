package com.outfitario.wardrobe;

import com.outfitario.catalog.Category;
import com.outfitario.catalog.Pattern;
import com.outfitario.catalog.Style;
import com.outfitario.user.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "garments")
@Getter
@Setter
@NoArgsConstructor
public class Garment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "public_id", nullable = false, unique = true, length = 36, updatable = false)
    private String publicId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, updatable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pattern_id")
    private Pattern pattern;

    @Column(length = 80)
    private String name;

    @Column(length = 500)
    private String notes;

    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(nullable = false)
    private int formality = 3;

    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(nullable = false)
    private int warmth = 3;

    @Column(name = "purchase_price", precision = 10, scale = 2)
    private BigDecimal purchasePrice;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private GarmentStatus status = GarmentStatus.DRAFT;

    @Column(name = "is_favorite", nullable = false)
    private boolean favorite;

    @Column(name = "times_worn", nullable = false)
    private int timesWorn;

    @Column(name = "last_worn_on")
    private LocalDate lastWornOn;

    @Column(name = "user_confirmed_at")
    private Instant userConfirmedAt;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "garment", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<GarmentColor> colors = new ArrayList<>();

    @ManyToMany
    @JoinTable(name = "garment_styles",
            joinColumns = @JoinColumn(name = "garment_id"),
            inverseJoinColumns = @JoinColumn(name = "style_id"))
    private Set<Style> styles = new HashSet<>();

    @ElementCollection
    @CollectionTable(name = "garment_seasons", joinColumns = @JoinColumn(name = "garment_id"))
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "season", nullable = false, length = 10)
    private Set<Season> seasons = new HashSet<>();

    @PrePersist
    void prePersist() {
        if (publicId == null) {
            publicId = UUID.randomUUID().toString();
        }
    }

    // ---- Comportamiento de dominio (reglas de negocio junto a los datos) ----

    public void confirm(Instant now) {
        if (status != GarmentStatus.DRAFT) {
            throw new IllegalStateException("Solo se confirman prendas en borrador");
        }
        status = GarmentStatus.ACTIVE;
        userConfirmedAt = now;
    }

    public void markWorn(LocalDate day) {
        timesWorn++;
        if (lastWornOn == null || day.isAfter(lastWornOn)) {
            lastWornOn = day;
        }
    }
}
