package com.outfitario.wardrobe;

import com.outfitario.catalog.Color;
import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.io.Serializable;

/** Tabla intermedia con atributos propios (porcentaje, tono medido): se modela como entidad. */
@Entity
@Table(name = "garment_colors")
@Getter
@Setter
@NoArgsConstructor
public class GarmentColor {

    @EmbeddedId
    private Id id = new Id();

    @MapsId("garmentId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "garment_id")
    private Garment garment;

    @MapsId("colorId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "color_id")
    private Color color;

    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(nullable = false)
    private int percentage = 100;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "detected_hex", length = 7)
    private String detectedHex;

    @Column(name = "is_primary", nullable = false)
    private boolean primary;

    @Embeddable
    @Getter
    @Setter
    @NoArgsConstructor
    @EqualsAndHashCode
    public static class Id implements Serializable {
        @Column(name = "garment_id")
        private Long garmentId;
        @Column(name = "color_id")
        private Long colorId;
    }
}
