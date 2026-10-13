package com.outfitario.outfit;

import com.outfitario.catalog.Slot;
import com.outfitario.wardrobe.Garment;
import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.io.Serializable;

/** Prenda dentro de un outfit, con el hueco que ocupa y su orden de dibujo en el avatar. */
@Entity
@Table(name = "outfit_items")
@Getter
@Setter
@NoArgsConstructor
public class OutfitItem {

    @EmbeddedId
    private Id id = new Id();

    @MapsId("outfitId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "outfit_id")
    private Outfit outfit;

    @MapsId("garmentId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "garment_id")
    private Garment garment;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private Slot slot;

    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(name = "layer_order", nullable = false)
    private int layerOrder;

    @Embeddable
    @Getter
    @Setter
    @NoArgsConstructor
    @EqualsAndHashCode
    public static class Id implements Serializable {
        @Column(name = "outfit_id")
        private Long outfitId;
        @Column(name = "garment_id")
        private Long garmentId;
    }
}
