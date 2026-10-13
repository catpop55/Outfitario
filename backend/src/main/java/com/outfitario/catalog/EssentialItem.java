package com.outfitario.catalog;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Prenda básica de referencia («fondo de armario») con la que se detectan los huecos del armario. */
@Entity
@Table(name = "essential_items")
@Getter
@NoArgsConstructor
public class EssentialItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "color_id")
    private Color color;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pattern_id")
    private Pattern pattern;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "style_id")
    private Style style;

    /** MENSWEAR, WOMENSWEAR o UNISEX */
    @Column(nullable = false, length = 12)
    private String target;

    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(nullable = false)
    private int formality;

    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(nullable = false)
    private int warmth;

    /** 1 imprescindible · 5 opcional */
    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(nullable = false)
    private int priority;

    @Column(name = "is_active", nullable = false)
    private boolean active;
}
