package com.outfitario.outfit;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/** Peso de un rasgo en los gustos del usuario (entre −3 y +3). EXPLICIT = declarado · LEARNED = aprendido. */
@Entity
@Table(name = "user_preferences")
@Getter
@Setter
@NoArgsConstructor
public class UserPreference {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "feature_type", nullable = false, length = 20)
    private String featureType;

    @Column(name = "feature_key", nullable = false, length = 100)
    private String featureKey;

    @Column(nullable = false, precision = 7, scale = 4)
    private BigDecimal weight = BigDecimal.ZERO;

    @Column(nullable = false, length = 10)
    private String source = "LEARNED";

    @Column(nullable = false)
    private int interactions;

    public UserPreference(Long userId, String featureType, String featureKey) {
        this.userId = userId;
        this.featureType = featureType;
        this.featureKey = featureKey;
    }

    /** Clave «TIPO|clave» con la que el motor busca el peso. */
    public String featureId() {
        return featureType + "|" + featureKey;
    }
}
