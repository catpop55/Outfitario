package com.outfitario.catalog;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Ocasión de uso (trabajo, cita, boda...) con el rango de formalidad que admite. */
@Entity
@Table(name = "occasions")
@Getter
@NoArgsConstructor
public class Occasion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String code;

    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(name = "min_formality", nullable = false)
    private int minFormality;

    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(name = "max_formality", nullable = false)
    private int maxFormality;

    @Column(length = 40)
    private String icon;

    @Column(name = "sort_order", nullable = false)
    private short sortOrder;
}
