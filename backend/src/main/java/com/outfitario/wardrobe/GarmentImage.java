package com.outfitario.wardrobe;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

/** Fichero de imagen de una prenda. En la BD solo se guarda la clave; el fichero está en el almacenamiento privado. */
@Entity
@Table(name = "garment_images")
@Getter
@Setter
@NoArgsConstructor
public class GarmentImage {

    public enum ImageType { ORIGINAL, CUTOUT, THUMBNAIL }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "garment_id", nullable = false)
    private Garment garment;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "image_type", nullable = false, length = 20)
    private ImageType imageType;

    @Column(name = "storage_key", nullable = false)
    private String storageKey;

    @Column(name = "mime_type", nullable = false, length = 30)
    private String mimeType;

    @Column(name = "width_px", nullable = false)
    private int widthPx;

    @Column(name = "height_px", nullable = false)
    private int heightPx;

    @Column(name = "size_bytes", nullable = false)
    private int sizeBytes;

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Instant createdAt;

    public GarmentImage(ImageType type, String storageKey, int width, int height, int sizeBytes) {
        this(type, storageKey, "image/jpeg", width, height, sizeBytes);
    }

    public GarmentImage(ImageType type, String storageKey, String mimeType, int width, int height, int sizeBytes) {
        this.imageType = type;
        this.storageKey = storageKey;
        this.mimeType = mimeType;
        this.widthPx = width;
        this.heightPx = height;
        this.sizeBytes = sizeBytes;
    }
}
