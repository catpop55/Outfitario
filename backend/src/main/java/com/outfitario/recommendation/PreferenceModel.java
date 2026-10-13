package com.outfitario.recommendation;

import com.outfitario.recommendation.OutfitEngine.Item;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Modelo de gustos del usuario (apartado 7.8 de la documentación).
 * Cada outfit se describe con «rasgos» (colores, pares de colores, estilos, categorías, estampados y pares de prendas).
 * Cada rasgo tiene un peso entre −3 y +3 que se ajusta con las reacciones del usuario.
 */
public final class PreferenceModel {

    private PreferenceModel() {}

    /** Tipo de rasgo con su importancia c_tipo (un par de prendas concretas dice más que una categoría suelta). */
    public enum FeatureType {
        GARMENT_PAIR(1.5), COLOR_PAIR(1.2), STYLE(1.0), COLOR(0.8), CATEGORY(0.5), PATTERN(0.5);

        public final double importance;

        FeatureType(double importance) {
            this.importance = importance;
        }
    }

    public record Feature(FeatureType type, String key) {
        /** Clave única «TIPO|clave» con la que se busca su peso. */
        public String id() {
            return type.name() + "|" + key;
        }
    }

    /** Señal de cada reacción: ponérselo es lo más fiable; ignorarlo apenas cuenta. */
    public enum Signal {
        WEAR(2.0), SAVE(1.5), LIKE(1.0), SKIP(-0.2), DISLIKE(-1.5);

        public final double value;

        Signal(double value) {
            this.value = value;
        }
    }

    static final double DECAY = 0.98;          // los gustos antiguos pierden fuerza poco a poco
    static final double LEARNING_RATE = 0.1;
    static final double LIMIT = 3.0;           // ninguna racha de valoraciones domina para siempre

    /** Rasgos de un conjunto de prendas. */
    public static Set<Feature> features(List<Item> items) {
        Set<Feature> features = new LinkedHashSet<>();
        List<String> colors = new ArrayList<>();
        for (Item it : items) {
            if (it.colorCode() != null) {
                features.add(new Feature(FeatureType.COLOR, it.colorCode()));
                if (!colors.contains(it.colorCode())) colors.add(it.colorCode());
            }
            it.styles().forEach(s -> features.add(new Feature(FeatureType.STYLE, s)));
            features.add(new Feature(FeatureType.CATEGORY, it.categoryCode()));
            if (it.patternBoldness() > 0 && it.patternCode() != null) {
                features.add(new Feature(FeatureType.PATTERN, it.patternCode()));
            }
        }
        for (int i = 0; i < colors.size(); i++) {
            for (int j = i + 1; j < colors.size(); j++) {
                features.add(new Feature(FeatureType.COLOR_PAIR, pair(colors.get(i), colors.get(j))));
            }
        }
        List<Item> main = items.stream().filter(it -> OutfitEngine.isMain(it.slot())).toList();
        for (int i = 0; i < main.size(); i++) {
            for (int j = i + 1; j < main.size(); j++) {
                features.add(new Feature(FeatureType.GARMENT_PAIR,
                        pair(String.valueOf(main.get(i).id()), String.valueOf(main.get(j).id()))));
            }
        }
        return features;
    }

    /** Criterio «gustos personales»: 0,5 + 0,5·tanh(r / 1,5), con r la media ponderada de los pesos. Sin datos, 0,5. */
    public static double affinity(Set<Feature> features, Map<String, Double> weights) {
        if (features.isEmpty() || weights.isEmpty()) {
            return 0.5;
        }
        double weighted = 0, total = 0;
        for (Feature f : features) {
            weighted += weights.getOrDefault(f.id(), 0.0) * f.type().importance;
            total += f.type().importance;
        }
        return 0.5 + 0.5 * Math.tanh((weighted / total) / 1.5);
    }

    /** w ← limitar(w·0,98 + 0,1·señal·c_tipo·foco, −3, +3) */
    public static double update(double current, Signal signal, FeatureType type, double focus) {
        double w = current * DECAY + LEARNING_RATE * signal.value * type.importance * focus;
        return Math.max(-LIMIT, Math.min(LIMIT, w));
    }

    /**
     * Si un «no me gusta» indica el motivo, la señal se aplica entera a los rasgos de ese tipo y a un tercio a los demás.
     * Motivos que no tienen que ver con los gustos (tiempo, comodidad...) se aplican a un tercio a todo.
     */
    public static double focus(String reason, FeatureType type) {
        if (reason == null) {
            return 1.0;
        }
        Set<FeatureType> target = switch (reason) {
            case "COLORS" -> EnumSet.of(FeatureType.COLOR, FeatureType.COLOR_PAIR);
            case "STYLE", "NOT_MY_STYLE" -> EnumSet.of(FeatureType.STYLE, FeatureType.CATEGORY, FeatureType.PATTERN);
            default -> EnumSet.noneOf(FeatureType.class);
        };
        return target.contains(type) ? 1.0 : 1.0 / 3;
    }

    private static String pair(String a, String b) {
        return a.compareTo(b) <= 0 ? a + "|" + b : b + "|" + a;
    }
}
