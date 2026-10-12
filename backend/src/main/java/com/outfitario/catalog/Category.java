package com.outfitario.catalog;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "categories")
@Getter
@NoArgsConstructor
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private Category parent;

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private Slot slot;

    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(name = "layer_level", nullable = false)
    private int layerLevel;

    @Column(nullable = false, length = 12)
    private String target;

    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(name = "default_formality", nullable = false)
    private int defaultFormality;

    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(name = "default_warmth", nullable = false)
    private int defaultWarmth;

    @Column(name = "sort_order", nullable = false)
    private short sortOrder;

    @Column(name = "is_active", nullable = false)
    private boolean active;
}
