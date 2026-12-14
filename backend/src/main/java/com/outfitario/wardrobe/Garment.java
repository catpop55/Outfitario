package com.outfitario.wardrobe;

import com.outfitario.catalog.Category;
import com.outfitario.catalog.Color;
import com.outfitario.catalog.Material;
import com.outfitario.catalog.Pattern;
import com.outfitario.catalog.Style;
import com.outfitario.common.DomainException;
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
import java.util.Collection;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "garments")
@Getter
@Setter
@NoArgsConstructor
public class Garment {

    /** Estados en los que la prenda está en el armario (los borradores y las candidatas de tienda no). */
    private static final Set<GarmentStatus> IN_WARDROBE =
            EnumSet.of(GarmentStatus.ACTIVE, GarmentStatus.IN_LAUNDRY, GarmentStatus.ARCHIVED);

    /** Un color de la prenda con su porcentaje de superficie y el tono exacto medido en la foto. */
    public record ColorPart(Color color, int percentage, String detectedHex) {}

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

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "material_id")
    private Material material;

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

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private GarmentSource source = GarmentSource.PHOTO;

    @Column(name = "is_favorite", nullable = false)
    private boolean favorite;

    @Column(name = "times_worn", nullable = false)
    private int timesWorn;

    @Column(name = "last_worn_on")
    private LocalDate lastWornOn;

    @Column(name = "ai_confidence", precision = 4, scale = 3)
    private BigDecimal aiConfidence;

    @Column(name = "ai_analyzed_at")
    private Instant aiAnalyzedAt;

    @Column(name = "user_confirmed_at")
    private Instant userConfirmedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "garment", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<GarmentColor> colors = new ArrayList<>();

    @OneToMany(mappedBy = "garment", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<GarmentImage> images = new ArrayList<>();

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
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    // ---- Comportamiento de dominio (reglas de negocio junto a los datos) ----

    /** El usuario revisa el borrador y lo confirma: pasa al armario. Exige un tipo de prenda concreto. */
    public void confirm(Instant now) {
        if (status != GarmentStatus.DRAFT) {
            throw new IllegalStateException("Solo se confirman prendas en borrador");
        }
        if (!isCategoryConfirmed()) {
            throw new DomainException("garment.categoryRequired");
        }
        status = GarmentStatus.ACTIVE;
        userConfirmedAt = now;
    }

    /** Las categorías «grupo» (TOPS, BOTTOMS...) solo se usan como provisional mientras no se elige el tipo. */
    public boolean isCategoryConfirmed() {
        return category != null && category.getParent() != null;
    }

    /** Activa ↔ en la lavadora ↔ archivada. Los borradores se confirman con confirm(). */
    public void changeStatus(GarmentStatus target) {
        if (target == status) {
            return;
        }
        if (!IN_WARDROBE.contains(status) || !IN_WARDROBE.contains(target)) {
            throw new DomainException("garment.invalidStatusChange");
        }
        status = target;
    }

    /** Modo tienda: «la he comprado». La candidata pasa al armario conservando su origen y su precio (RN-18). */
    public void purchase(Instant now) {
        if (status != GarmentStatus.CANDIDATE) {
            throw new DomainException("shop.alreadyDecided");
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

    /**
     * Sustituye la composición de color. Las filas existentes se actualizan en lugar de borrarse y crearse
     * de nuevo: Hibernate ejecuta los INSERT antes que los DELETE y chocaría con la clave primaria.
     */
    public void setColorComposition(List<ColorPart> parts) {
        Set<Long> keep = new HashSet<>();
        parts.forEach(p -> keep.add(p.color().getId()));
        colors.removeIf(c -> !keep.contains(c.getColor().getId()));
        boolean first = true;
        for (ColorPart part : parts) {
            GarmentColor gc = colors.stream()
                    .filter(c -> c.getColor().getId().equals(part.color().getId()))
                    .findFirst()
                    .orElseGet(() -> {
                        GarmentColor created = new GarmentColor();
                        created.setGarment(this);
                        created.setColor(part.color());
                        colors.add(created);
                        return created;
                    });
            gc.setPercentage(part.percentage());
            gc.setDetectedHex(part.detectedHex());
            gc.setPrimary(first);
            first = false;
        }
    }

    public void replaceStyles(Collection<Style> newStyles) {
        styles.clear();
        styles.addAll(newStyles);
    }

    public void replaceSeasons(Collection<Season> newSeasons) {
        seasons.clear();
        seasons.addAll(newSeasons);
    }

    public void addImage(GarmentImage image) {
        image.setGarment(this);
        images.add(image);
    }

    public void removeImage(GarmentImage.ImageType type) {
        images.removeIf(i -> i.getImageType() == type);
    }

    public Optional<GarmentImage> image(GarmentImage.ImageType type) {
        return images.stream().filter(i -> i.getImageType() == type).findFirst();
    }
}
