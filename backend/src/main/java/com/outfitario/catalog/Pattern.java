package com.outfitario.catalog;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "patterns")
@Getter
@NoArgsConstructor
public class Pattern {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String code;

    /** 0 liso · 1 sutil · 2 medio · 3 llamativo */
    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(nullable = false)
    private int boldness;
}
