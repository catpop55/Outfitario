package com.outfitario.insights;

import com.outfitario.catalog.EssentialItem;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

/** Hueco detectado en el armario de un usuario (OPEN), descartado por él (DISMISSED) o ya cubierto (RESOLVED). */
@Entity
@Table(name = "wardrobe_gaps")
@Getter
@Setter
@NoArgsConstructor
public class WardrobeGap {

    public static final String OPEN = "OPEN";
    public static final String DISMISSED = "DISMISSED";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "gap_type", nullable = false, length = 20)
    private String gapType = "ESSENTIAL_ITEM";

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "essential_item_id")
    private EssentialItem essentialItem;

    @Column(name = "unlock_count", nullable = false)
    private int unlockCount;

    @Column(name = "priority_score", nullable = false, precision = 6, scale = 2)
    private BigDecimal priorityScore = BigDecimal.ZERO;

    @Column(nullable = false, length = 20)
    private String status = OPEN;

    @Column(name = "computed_at", nullable = false)
    private Instant computedAt;
}
